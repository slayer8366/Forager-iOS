package com.zynergylabs.forager.app.settings

import com.zynergylabs.forager.app.alert.IosSundownPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.dataUsingEncoding
import platform.Foundation.create
import platform.posix.usleep

/**
 * The store over its file (seams S1, S3, S4): the four types and their removal; a value of another type; a restart; the
 * whole file failing (S4: it can, so the notice is built); a file that cannot be read (held, never overwritten); the phone
 * locked; the exclusion on the folder and on the file after every replace.
 */
class FileSettingsStoreTest {
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    @OptIn(BetaInteropApi::class)
    private fun bytes(text: String): NSData = checkNotNull(NSString.create(string = text).dataUsingEncoding(NSUTF8StringEncoding))

    @Test
    fun eachTypeIsReadBackAcrossARestartAndANullPutRemoves() {
        val store = rig.open()
        store.putString("s", "text")
        store.putBoolean("b", false)
        store.putLong("l", 0)
        store.putDouble("d", 0.1 + 0.2)
        val again = rig.open()
        assertEquals("text", again.string("s"))
        assertEquals(false, again.boolean("b"), "false is a value")
        assertEquals(0L, again.long("l"), "zero is a value")
        assertEquals(0.1 + 0.2, again.double("d"), "a double read back exactly")
        again.putString("s", null)
        again.putBoolean("b", null)
        assertNull(rig.open().string("s"))
        assertNull(rig.open().boolean("b"))
        assertEquals(setOf("l", "d"), rig.onDisk()?.keys)
    }

    @Test
    fun aValueAskedAsAnotherTypeReadsNullAndIsLogged() {
        val store = rig.open()
        store.putBoolean("k", true)
        assertNull(store.string("k"))
        assertNull(store.long("k"))
        assertEquals(true, store.boolean("k"), "the value itself is kept")
        assertEquals(2, rig.logged.count { it.contains("'k' is not") }, "logged: ${rig.logged}")
    }

    @Test
    fun aBooleanAndAWholeNumberStayApartOnDisk() {
        val store = rig.open()
        store.putBoolean("b", true)
        store.putLong("one", 1)
        store.putDouble("two", 2.0)
        assertEquals(mapOf("b" to SettingValue.Flag(true), "one" to SettingValue.Whole(1), "two" to SettingValue.Real(2.0)), rig.onDisk())
    }

    @Test
    fun everyPutIsSaidOnChanges() = runTest {
        val store = rig.open()
        val seen = async(start = CoroutineStart.UNDISPATCHED) { store.changes.first() }
        store.putLong("margin", 30)
        assertEquals("margin", seen.await())
    }

    @Test
    fun twoStoreClassesOverOneStoreSeeOneWrite() = runTest {
        val store = rig.open()
        IosSundownPreferences(store).setDarknessMarginMinutes(45).getOrThrow()
        assertEquals(45, IosSundownPreferences(store).getDarknessMarginMinutes().getOrThrow())
    }

    /** S4: the file can fail as a whole. Android's rule: started afresh, logged with the file's name, said once. */
    @Test
    fun aFileThatIsNotASettingsListIsResetLoggedAndSaidOnce() = runTest {
        rig.open().putString("app_theme.mode", "DARK")
        rig.io.prepareFolder()
        PlistSettingsFileIo(rig.path).write(bytes("not a property list"))
        val store = rig.open()
        assertNull(store.string("app_theme.mode"))
        assertEquals(emptyMap(), rig.onDisk(), "the fresh file")
        assertTrue(rig.logged.any { it.contains("The settings file 'settings.plist' could not be read; reset to its defaults.") }, "logged: ${rig.logged}")
        assertEquals(Unit, withTimeoutOrNull(1_000) { store.settingsReset.first() }, "the reset was not said")
        assertNull(withTimeoutOrNull(1_000) { store.settingsReset.first() }, "the reset was said twice")
        assertNull(withTimeoutOrNull(1_000) { rig.open().settingsReset.first() }, "the next launch said it again")
    }

    @Test
    fun aListThatIsNotADictionaryIsCorruptToo() {
        rig.io.prepareFolder()
        PlistSettingsFileIo(rig.path).write(bytes("<?xml version=\"1.0\"?><plist version=\"1.0\"><array><string>x</string></array></plist>"))
        assertTrue(decodeSettings(bytes("<?xml version=\"1.0\"?><plist version=\"1.0\"><array/></plist>")) is DecodedSettings.Corrupt)
        rig.open()
        assertEquals(emptyMap(), rig.onDisk())
    }

    @Test
    fun aSoundFileSaysNoReset() = runTest {
        rig.open().putLong("x", 1)
        assertNull(withTimeoutOrNull(1_000) { rig.open().settingsReset.first() })
    }

    /** A file that is there and cannot be read: held in memory, never written over, no reset; a retry reads it. */
    @Test
    fun anUnreadableFileIsNeverOverwrittenAndARetryReadsIt() {
        rig.open().putString("app_theme.mode", "DARK")
        rig.io.unreadable = true
        val writesBefore = rig.io.writes
        val store = rig.open()
        assertEquals(StoreMode.HELD, store.mode)
        assertNull(store.string("app_theme.mode"))
        store.putLong("sundown.darkness_margin_minutes", 30)
        assertEquals(writesBefore, rig.io.writes, "the unreadable file was written")
        assertEquals(SettingValue.Text("DARK"), rig.onDisk()?.get("app_theme.mode"))
        rig.io.unreadable = false
        store.retry()
        assertEquals("DARK", store.string("app_theme.mode"), "the file's value after the retry")
        assertEquals(30L, store.long("sundown.darkness_margin_minutes"), "the change made while held")
        assertEquals(SettingValue.Whole(30), rig.onDisk()?.get("sundown.darkness_margin_minutes"), "the held change written")
    }

    @Test
    fun aValueOfNoSettingsTypeInTheFileIsSkippedAndLogged() {
        rig.io.prepareFolder()
        PlistSettingsFileIo(rig.path).write(
            bytes(
                "<?xml version=\"1.0\"?><plist version=\"1.0\"><dict><key>a</key><date>2026-01-01T00:00:00Z</date>" +
                    "<key>b</key><string>kept</string></dict></plist>",
            ),
        )
        val store = rig.open()
        assertEquals("kept", store.string("b"))
        assertNull(store.string("a"))
        assertTrue(rig.logged.any { it.contains("'a' is of no setting's type") }, "logged: ${rig.logged}")
    }

    /** S3: the folder and the file excluded from backup, read back from a fresh NSURL, after the first write and a replace. */
    @Test
    fun theFolderAndTheFileAreExcludedFromBackupAfterEveryWrite() {
        val store = rig.open()
        assertEquals(true, excludedFromBackup(rig.folder), "the folder")
        assertEquals(true, excludedFromBackup(rig.path), "the file, first written")
        store.putLong("x", 1)
        assertEquals(true, excludedFromBackup(rig.path), "the file, replaced")
        store.putLong("x", 2)
        assertEquals(true, excludedFromBackup(rig.path), "the file, replaced again")
    }

    /**
     * Recorded, not gating (seam S3): does a file replaced by an atomic write keep its own backup exclusion when it is not set
     * again? The store sets it after every replace whatever this prints.
     */
    @Test
    fun recordedWhetherAReplacedFileKeepsItsExclusion() {
        val noReapply = PlistSettingsFileIo(rig.path, SettingsFileCalls(excludeFile = {}))
        noReapply.prepareFolder()
        PlistSettingsFileIo(rig.path).write(encodeSettings(mapOf("x" to SettingValue.Whole(1))))
        val first = excludedFromBackup(rig.path)
        noReapply.write(encodeSettings(mapOf("x" to SettingValue.Whole(2))))
        usleep(10_000u)
        println("SETTINGS FILES: excluded after the first write $first; after a replace with no re-apply ${excludedFromBackup(rig.path)} (folder ${excludedFromBackup(rig.folder)})")
    }

    /** The database's S2 rule for the settings: an exclusion call that does nothing is seen. */
    @Test
    fun aFileExclusionThatDoesNothingIsSeen() {
        val io = PlistSettingsFileIo(rig.path, SettingsFileCalls(excludeFile = {}))
        io.prepareFolder()
        io.write(encodeSettings(emptyMap()))
        assertEquals(false, excludedFromBackup(rig.path) ?: false, "a file never excluded read as excluded: the check cannot see the fault")
    }
}
