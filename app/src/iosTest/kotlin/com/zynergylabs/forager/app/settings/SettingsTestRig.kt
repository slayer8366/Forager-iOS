@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zynergylabs.forager.app.settings

import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDefaults
import platform.Foundation.create
import platform.Foundation.dataUsingEncoding

/** A fresh settings file path in its own temporary folder, and an old store of its own (a fresh suite). */
internal class SettingsRig {
    val folder: String = NSTemporaryDirectory().trimEnd('/') + "/forager-settings-test/" + NSUUID().UUIDString + "/" + SETTINGS_FOLDER
    val path = "$folder/$SETTINGS_FILE_NAME"
    private val suite = "forager.settings.test.${NSUUID().UUIDString}"
    val old: NSUserDefaults = checkNotNull(NSUserDefaults(suiteName = suite))
    val logged = mutableListOf<String>()
    var locked = false
    val io = FaultyIo(PlistSettingsFileIo(path))

    fun open(checkpoint: (String) -> Unit = {}): FileSettingsStore =
        FileSettingsStore.open(io, old, { !locked }, { logged += it; println("SETTINGS TEST: $it") }, checkpoint)

    fun dispose() {
        NSUserDefaults.standardUserDefaults.removePersistentDomainForName(suite)
        NSFileManager.defaultManager.removeItemAtPath(folder.substringBeforeLast('/'), null)
    }

    /** The file's values as read from disk now, or null when there is no readable settings list. */
    fun onDisk(): Map<String, SettingValue>? {
        val read = PlistSettingsFileIo(path).read()
        val decoded = (read as? FileRead.Bytes)?.let { decodeSettings(it.data) }
        if (decoded !is DecodedSettings.Read) println("SETTINGS TEST: on disk: $read; ${decoded ?: "not decoded"}")
        return (decoded as? DecodedSettings.Read)?.values
    }

    fun fileExists() = NSFileManager.defaultManager.fileExistsAtPath(path)

    @OptIn(kotlinx.cinterop.BetaInteropApi::class)
    fun textBytes(text: String): NSData =
        checkNotNull(platform.Foundation.NSString.create(string = text).dataUsingEncoding(platform.Foundation.NSUTF8StringEncoding))
}

/** The real file with faults to switch on: a write that fails, a read that is refused, bytes changed on the way back. */
internal class FaultyIo(private val real: PlistSettingsFileIo) : SettingsFileIo {
    override val path get() = real.path
    var failWrites = false
    var unreadable = false
    var readInstead: NSData? = null
    var writes = 0

    override fun prepareFolder() = real.prepareFolder()

    override fun read(): FileRead {
        val read = real.read()
        if (read is FileRead.Missing) return read
        if (unreadable) return FileRead.Unreadable("NSCocoaErrorDomain 257: refused (the test's)")
        readInstead?.let { return FileRead.Bytes(it) }
        return read
    }

    override fun write(data: NSData) {
        writes++
        if (failWrites) throw IllegalStateException("the test's failed write")
        real.write(data)
    }

    override fun remove() = real.remove()
}

/** What the backup exclusion reads at [path], from a new NSURL each time (no cached value), as the database's test reads it. */
internal fun excludedFromBackup(path: String): Boolean? =
    (NSURL.fileURLWithPath(path).resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), null)
        ?.get(NSURLIsExcludedFromBackupKey) as NSNumber?)?.boolValue

/** Thrown at a checkpoint: the app killed there. */
internal class Killed(at: String) : RuntimeException("killed at $at")
