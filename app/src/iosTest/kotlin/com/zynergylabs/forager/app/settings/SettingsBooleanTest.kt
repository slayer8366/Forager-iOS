@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.settings

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create

/**
 * App run 51904904747 on f5cc678: every boolean came back a whole number ("b=Whole(value=0)", "t=Whole(value=1)" for
 * Flag(false), Flag(true)). Each of true, false, 0, 1, 1.0, 0.0 and "true" is written and read back as its own type; the
 * file's text is printed and asserted: booleans `<true/>` and `<false/>`, numbers `<integer>` and `<real>`, the text a
 * `<string>`. And the old store's booleans are read as the old class read them (`boolForKey`).
 */
class SettingsBooleanTest {
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    private val matrix = linkedMapOf(
        "flag.true" to SettingValue.Flag(true), "flag.false" to SettingValue.Flag(false),
        "whole.0" to SettingValue.Whole(0), "whole.1" to SettingValue.Whole(1),
        "real.1" to SettingValue.Real(1.0), "real.0" to SettingValue.Real(0.0),
        "text.true" to SettingValue.Text("true"),
    )

    private fun text(): String {
        val data = encodeSettings(matrix)
        return checkNotNull(NSString.create(data = data, encoding = NSUTF8StringEncoding)?.toString())
    }

    /** The text after one key: what the list holds for it, e.g. `<true/>`. */
    private fun valueAfter(text: String, key: String): String =
        text.substringAfter("<key>$key</key>").trimStart().substringBefore("\n").trim()

    @Test
    fun theFilesTextWritesBooleansAsBooleansAndNumbersAsNumbers() {
        val text = text()
        println("SETTINGS BOOLEAN: the list as written:\n$text")
        assertEquals("<true/>", valueAfter(text, "flag.true"))
        assertEquals("<false/>", valueAfter(text, "flag.false"))
        assertEquals("<integer>0</integer>", valueAfter(text, "whole.0"))
        assertEquals("<integer>1</integer>", valueAfter(text, "whole.1"))
        assertTrue(valueAfter(text, "real.1").startsWith("<real>"), valueAfter(text, "real.1"))
        assertTrue(valueAfter(text, "real.0").startsWith("<real>"), valueAfter(text, "real.0"))
        assertEquals("<string>true</string>", valueAfter(text, "text.true"))
    }

    @Test
    fun eachValueIsDecodedAsItsOwnType() {
        assertEquals(DecodedSettings.Read(matrix, emptyList()), decodeSettings(encodeSettings(matrix)))
    }

    /** A list written by hand, as Foundation writes it: `<true/>` is a boolean, `<integer>1</integer>` a number. */
    @Test
    fun aHandWrittenListDecodesBooleansAndNumbersApart() {
        val xml = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><plist version=\"1.0\"><dict>" +
            "<key>t</key><true/><key>f</key><false/><key>one</key><integer>1</integer><key>zero</key><integer>0</integer>" +
            "<key>r</key><real>1</real></dict></plist>"
        assertEquals(
            DecodedSettings.Read(mapOf("t" to SettingValue.Flag(true), "f" to SettingValue.Flag(false), "one" to SettingValue.Whole(1),
                "zero" to SettingValue.Whole(0), "r" to SettingValue.Real(1.0)), emptyList()),
            decodeSettings(rig.textBytes(xml)),
        )
    }

    @Test
    fun eachValueIsReadBackByAStoreOnTheFileAsItsOwnType() {
        val store = rig.open()
        store.putBoolean("t", true)
        store.putBoolean("f", false)
        store.putLong("one", 1)
        store.putLong("zero", 0)
        store.putDouble("r1", 1.0)
        store.putDouble("r0", 0.0)
        store.putString("s", "true")
        val again = rig.open()
        assertEquals(true, again.boolean("t"))
        assertEquals(false, again.boolean("f"))
        assertEquals(1L, again.long("one"))
        assertEquals(0L, again.long("zero"))
        assertEquals(1.0, again.double("r1"))
        assertEquals(0.0, again.double("r0"))
        assertEquals("true", again.string("s"))
        assertEquals(null, again.long("t"), "a boolean read as a number")
        assertEquals(null, again.boolean("one"), "a number read as a boolean")
    }

    /**
     * The old store: 9873677's classes read a boolean with `boolForKey` once `objectForKey` was not null, so an old 1 or "YES"
     * stored where a boolean is expected read true, and a 0 read false. The carry-over reads it the same way.
     */
    @Test
    fun oldBooleansStoredAsNumbersOrTextAreCarriedAsTheOldClassReadThem() {
        rig.old.setInteger(1, "forager.offTrack.reminderEnabled")
        rig.old.setInteger(0, "forager.sundown.alertsEnabled")
        rig.old.setObject("YES", "record.w6-shown")
        rig.open()
        val disk = rig.onDisk().orEmpty()
        assertEquals(SettingValue.Flag(true), disk["off_track_reminder.enabled"])
        assertEquals(SettingValue.Flag(false), disk["sundown.alerts_enabled"])
        assertEquals(SettingValue.Flag(true), disk["record.w6-shown"])
        assertFalse(disk.values.any { it is SettingValue.Whole }, "a boolean carried as a number: $disk")
    }
}
