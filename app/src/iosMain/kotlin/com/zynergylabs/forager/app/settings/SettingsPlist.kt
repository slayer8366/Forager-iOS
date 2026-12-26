package com.zynergylabs.forager.app.settings

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.toKString
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSDictionary
import platform.Foundation.NSError
import platform.Foundation.NSNumber
import platform.Foundation.NSMutableDictionary
import platform.Foundation.NSPropertyListXMLFormat_v1_0
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.getBytes
import platform.Foundation.NSPropertyListImmutable
import platform.Foundation.NSPropertyListSerialization
import platform.Foundation.allKeys

/** One stored value, with its type: what the file holds for a key. */
internal sealed interface SettingValue {
    data class Text(val value: String) : SettingValue
    data class Flag(val value: Boolean) : SettingValue
    data class Whole(val value: Long) : SettingValue
    data class Real(val value: Double) : SettingValue
}

/** The file's own key: its format, so a later build can tell what it reads. Never a setting. */
internal const val SETTINGS_FORMAT_KEY = "settings.format"
internal const val SETTINGS_FORMAT_VERSION = 1L

/** What the file's bytes held. */
internal sealed interface DecodedSettings {
    /** Every value; [skipped] the keys whose value is of no type a setting has (logged by the store, then ignored). */
    data class Read(val values: Map<String, SettingValue>, val skipped: List<String>) : DecodedSettings

    /** Not a property list, or not a dictionary at its top: the file as a whole cannot be read. */
    data class Corrupt(val reason: String) : DecodedSettings
}

/**
 * The values as an XML property list: one flat dictionary, key to string, boolean, integer or real, plus
 * [SETTINGS_FORMAT_KEY]. Built from Foundation's own objects, an `NSMutableDictionary` with `NSString` keys and values and
 * explicit `NSNumber`s, so each type is written as itself (`<true/>`, `<integer>`, `<real>`). App run 51897065431 on 0f672ed:
 * a Kotlin `Map` handed to `dataWithPropertyList` as a binary list gave bytes Foundation's own reader refused ("isn't in the
 * correct format") on the simulator, while an XML list decoded; so neither the Kotlin map nor the binary writer is used.
 * Throws with Foundation's error if the list cannot be made.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun encodeSettings(values: Map<String, SettingValue>): NSData = memScoped {
    val plist = NSMutableDictionary()
    plist.setObject(NSNumber(longLong = SETTINGS_FORMAT_VERSION), forKey = NSString.create(string = SETTINGS_FORMAT_KEY))
    values.forEach { (key, value) ->
        require(key != SETTINGS_FORMAT_KEY) { "'$SETTINGS_FORMAT_KEY' is the file's own key, not a setting" }
        val item: Any = when (value) {
            is SettingValue.Text -> NSString.create(string = value.value)
            is SettingValue.Flag -> NSNumber(bool = value.value)
            is SettingValue.Whole -> NSNumber(longLong = value.value)
            is SettingValue.Real -> NSNumber(double = value.value)
        }
        plist.setObject(item, forKey = NSString.create(string = key))
    }
    val error = alloc<ObjCObjectVar<NSError?>>()
    NSPropertyListSerialization.dataWithPropertyList(plist, NSPropertyListXMLFormat_v1_0, 0u, error.ptr)
        ?: throw IllegalStateException("could not make the settings list: ${error.value?.localizedDescription}")
}

/** The file's bytes read back: [DecodedSettings.Corrupt] when they are not a dictionary property list. */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
internal fun decodeSettings(data: NSData): DecodedSettings = memScoped {
    val error = alloc<ObjCObjectVar<NSError?>>()
    val parsed = NSPropertyListSerialization.propertyListWithData(data, NSPropertyListImmutable, null, error.ptr)
        ?: return DecodedSettings.Corrupt("not a property list: ${error.value?.localizedDescription} (${data.length} bytes, starting '${leadingText(data)}')")
    val entries: List<Pair<Any?, Any?>> = when (parsed) {
        is Map<*, *> -> parsed.entries.map { it.key to it.value }
        is NSDictionary -> parsed.allKeys.map { it to parsed.objectForKey(it) }
        else -> return DecodedSettings.Corrupt("the list is not a dictionary (${parsed::class.simpleName})")
    }
    val values = mutableMapOf<String, SettingValue>()
    val skipped = mutableListOf<String>()
    for ((k, v) in entries) {
        val key = k as? String ?: return DecodedSettings.Corrupt("a key that is not text ($k)")
        if (key == SETTINGS_FORMAT_KEY) continue
        val value = settingValueOf(v)
        if (value == null) skipped += key else values[key] = value
    }
    DecodedSettings.Read(values, skipped)
}

/** A list value as a setting: an `NSNumber` by its own type code (`c`/`B` boolean, `d`/`f` real, else integer). */
@OptIn(ExperimentalForeignApi::class)
private fun settingValueOf(v: Any?): SettingValue? = when (v) {
    is String -> SettingValue.Text(v)
    is NSNumber -> when (v.objCType?.toKString()) {
        "c", "B" -> SettingValue.Flag(v.boolValue)
        "d", "f" -> SettingValue.Real(v.doubleValue)
        else -> SettingValue.Whole(v.longLongValue)
    }
    is Boolean -> SettingValue.Flag(v)
    is Long -> SettingValue.Whole(v)
    is Int -> SettingValue.Whole(v.toLong())
    is Double -> SettingValue.Real(v)
    else -> null
}

/** The first bytes of [data] as printable text, for the log of a file that would not read ("bplist00", "<?xml ver"). */
@OptIn(ExperimentalForeignApi::class)
private fun leadingText(data: NSData): String {
    val n = minOf(data.length.toInt(), 16)
    if (n == 0) return ""
    val bytes = ByteArray(n)
    bytes.usePinned { data.getBytes(it.addressOf(0), n.toULong()) }
    return bytes.joinToString("") { b -> val c = b.toInt() and 0xFF; if (c in 0x20..0x7E) c.toChar().toString() else "\\x" + c.toString(16).padStart(2, '0') }
}
