@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zynergylabs.forager.app.settings

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSNumber

/**
 * App run 51897065431 on 0f672ed: every file the store wrote read back as "not a property list: The data couldn't be read
 * because it isn't in the correct format", while an XML list written by the tests decoded (aValueOfNoSettingsType... passed).
 * So the codec is tested by itself here, and the file on disk after a put, and every failure is logged with its cause.
 */
class SettingsPlistTest {
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    private val sample = mapOf(
        "s" to SettingValue.Text("DARK"), "b" to SettingValue.Flag(false), "t" to SettingValue.Flag(true),
        "l" to SettingValue.Whole(45), "zero" to SettingValue.Whole(0), "d" to SettingValue.Real(-7.25),
        "record.end-failed.track-a" to SettingValue.Flag(true),
    )

    @Test
    fun encodedSettingsDecodeToTheSameValues() {
        val decoded = decodeSettings(encodeSettings(sample))
        assertEquals(DecodedSettings.Read(sample, emptyList()), decoded)
    }

    @Test
    fun noSettingsEncodeToAnEmptyReadList() {
        assertEquals(DecodedSettings.Read(emptyMap(), emptyList()), decodeSettings(encodeSettings(emptyMap())))
    }

    @Test
    fun theFileIsOnDiskWithItsBytesAfterTheFirstPutAndReadsBack() {
        val store = rig.open()
        store.putString("app_theme.mode", "DARK")
        assertTrue(rig.fileExists(), "no file after the first put")
        val size = (NSFileManager.defaultManager.attributesOfItemAtPath(rig.path, null)?.get(NSFileSize) as NSNumber?)?.longLongValue ?: 0L
        assertTrue(size > 0, "the file is empty")
        assertEquals(mapOf("app_theme.mode" to SettingValue.Text("DARK")), rig.onDisk())
        assertTrue(rig.logged.none { it.startsWith("WARN") }, "warnings: ${rig.logged}")
    }

    @Test
    fun aReadBackThatDiffersIsLoggedWithItsCause() {
        rig.old.setObject("DARK", "forager.theme.mode")
        rig.io.readInstead = rig.textBytes("not a property list")
        rig.open()
        assertTrue(rig.logged.any { it.contains("did not read back as written") && it.contains("not a property list") }, "logged: ${rig.logged}")
    }

    @Test
    fun aFailedWriteIsLoggedWithItsCause() {
        val store = rig.open()
        rig.io.failWrites = true
        store.putLong("x", 1)
        assertTrue(rig.logged.any { it.contains("could not write the settings file") && it.contains("the test's failed write") }, "logged: ${rig.logged}")
    }
}
