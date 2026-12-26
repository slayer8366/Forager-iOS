package com.zynergylabs.forager.app.settings

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.Foundation.NSUserDefaults

/**
 * The move out of `NSUserDefaults` (seam S2; the owner, -411: "Remove them (Recommended)"): every row of the table under its
 * new key and type; the old keys removed only after the file reads back equal; and each failure case of
 * `FileSettingsStore`'s rules, the app's death stood for by a throw at a checkpoint.
 */
class SettingsCarryOverTest {
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    /** One planted value per row, as 9873677's class wrote it, and what the file must hold for it. */
    private data class Row(val plant: (NSUserDefaults) -> Unit, val old: String, val new: String, val expected: SettingValue)

    private val rows = listOf(
        Row({ it.setObject("DARK", "forager.theme.mode") }, "forager.theme.mode", "app_theme.mode", SettingValue.Text("DARK")),
        Row({ it.setInteger(45, "forager.sundown.darknessMarginMinutes") }, "forager.sundown.darknessMarginMinutes", "sundown.darkness_margin_minutes", SettingValue.Whole(45)),
        Row({ it.setBool(false, "forager.sundown.alertsEnabled") }, "forager.sundown.alertsEnabled", "sundown.alerts_enabled", SettingValue.Flag(false)),
        Row({ it.setBool(false, "forager.offTrack.reminderEnabled") }, "forager.offTrack.reminderEnabled", "off_track_reminder.enabled", SettingValue.Flag(false)),
        Row({ it.setObject("street", "map.basemap") }, "map.basemap", "map.basemap", SettingValue.Text("street")),
        Row({ it.setBool(true, "frame.cluster.portrait.onLeft") }, "frame.cluster.portrait.onLeft", "map.icon_cluster.portrait_left", SettingValue.Flag(true)),
        Row({ it.setDouble(81.5, "frame.cluster.portrait.offsetDp") }, "frame.cluster.portrait.offsetDp", "map.icon_cluster.portrait_offset_dp", SettingValue.Real(81.5)),
        Row({ it.setBool(false, "frame.cluster.landscape.onLeft") }, "frame.cluster.landscape.onLeft", "frame.cluster.landscape.onLeft", SettingValue.Flag(false)),
        Row({ it.setDouble(-20.25, "frame.cluster.landscape.offsetDp") }, "frame.cluster.landscape.offsetDp", "frame.cluster.landscape.offsetDp", SettingValue.Real(-20.25)),
        Row({ it.setDouble(45.123456789, "offlinePicker.lastLat") }, "offlinePicker.lastLat", "offline_map.last_picked_lat", SettingValue.Real(45.123456789)),
        Row({ it.setDouble(-122.987654321, "offlinePicker.lastLng") }, "offlinePicker.lastLng", "offline_map.last_picked_lng", SettingValue.Real(-122.987654321)),
        Row({ it.setInteger(12, "offlinePicker.lastRadiusKm") }, "offlinePicker.lastRadiusKm", "offline_map.last_picked_radius_km", SettingValue.Whole(12)),
        Row({ it.setBool(true, "record.w6-shown") }, "record.w6-shown", "record.w6-shown", SettingValue.Flag(true)),
        Row({ it.setBool(true, "record.end-failed.track-a") }, "record.end-failed.track-a", "record.end-failed.track-a", SettingValue.Flag(true)),
    )

    private fun plantAll() = rows.forEach { it.plant(rig.old) }

    private fun assertEveryRowArrived(store: FileSettingsStore, what: String) {
        val disk = rig.onDisk()
        rows.forEach { row ->
            assertEquals(row.expected, disk?.get(row.new), "$what: ${row.old} → ${row.new} on disk")
            val read: Any? = when (val e = row.expected) {
                is SettingValue.Text -> store.string(row.new)
                is SettingValue.Flag -> store.boolean(row.new)
                is SettingValue.Whole -> store.long(row.new)
                is SettingValue.Real -> store.double(row.new)
            }
            val want: Any = when (val e = row.expected) {
                is SettingValue.Text -> e.value
                is SettingValue.Flag -> e.value
                is SettingValue.Whole -> e.value
                is SettingValue.Real -> e.value
            }
            assertEquals(want, read, "$what: ${row.new} read")
        }
    }

    private fun assertOldEmpty(what: String) = assertEquals(emptyList(), oldKeysPresent(rig.old), "$what: old keys left")

    @Test
    fun theTableCoversEveryKindExactlyOnceWithAndroidsNamesWhereTheyAreAndroids() {
        assertEquals(13, CARRY_OVER_TABLE.size, "13 rows and the end-failed prefix: the 14 kinds")
        assertEquals(CARRY_OVER_TABLE.size, CARRY_OVER_TABLE.map { it.old }.toSet().size, "an old key twice")
        assertEquals(CARRY_OVER_TABLE.size, CARRY_OVER_TABLE.map { it.new }.toSet().size, "a new key twice")
        assertEquals(rows.map { it.old }.dropLast(1).toSet(), CARRY_OVER_TABLE.map { it.old }.toSet(), "the test's rows are the table's")
        val kept = CARRY_OVER_TABLE.filter { it.old == it.new }.map { it.old }.toSet()
        assertEquals(setOf("map.basemap", "frame.cluster.landscape.onLeft", "frame.cluster.landscape.offsetDp", "record.w6-shown"), kept)
    }

    /** Each row alone: carried under its new key and type, its old key removed, its origin "carried". */
    @Test
    fun eachRowAloneIsCarriedAndItsOldKeyRemoved() {
        rows.forEach { row ->
            val single = SettingsRig()
            try {
                row.plant(single.old)
                val store = single.open()
                assertEquals(mapOf(row.new to row.expected), single.onDisk(), "${row.old}: the file")
                assertNull(single.old.objectForKey(row.old), "${row.old}: the old key left")
                assertEquals(mapOf(row.new to SettingOrigin.CARRIED), store.origins(), "${row.old}: origin")
                assertEquals(1, store.carriedCount, "${row.old}: carried")
            } finally {
                single.dispose()
            }
        }
    }

    @Test
    fun everyRowTogetherArrivesAndASecondLaunchReadsTheFile() {
        plantAll()
        val first = rig.open()
        assertEveryRowArrived(first, "the move")
        assertEquals(14, first.carriedCount)
        assertOldEmpty("the move")
        val second = rig.open()
        assertEveryRowArrived(second, "the second launch")
        assertEquals(0, second.carriedCount, "the second launch carried something")
        assertTrue(second.origins().values.all { it == SettingOrigin.FILE }, "origins: ${second.origins()}")
    }

    @Test
    fun aNightModeOfAnotherTypeIsNotCarriedAndIsRemoved() {
        rig.old.setBool(true, "forager.theme.mode")
        val store = rig.open()
        assertNull(store.string("app_theme.mode"))
        assertNull(rig.old.objectForKey("forager.theme.mode"))
        assertTrue(rig.logged.any { it.contains("not carried") }, "logged: ${rig.logged}")
    }

    @Test
    fun nothingToMoveStillMakesTheFileSoTheMoveIsDone() {
        val store = rig.open()
        assertEquals(0, store.carriedCount)
        assertEquals(emptyMap(), rig.onDisk())
    }

    /** Killed after the write, before the read-back: the next launch finds the file and the old keys; the file wins. */
    @Test
    fun killedAfterTheWriteTheNextLaunchKeepsTheFileAndRemovesTheOldKeys() {
        plantAll()
        assertFailsWith<Killed> { rig.open { if (it == "written") throw Killed(it) } }
        assertEquals(rows.size, oldKeysPresent(rig.old).size, "the old keys were touched before the read-back")
        val next = rig.open()
        assertEveryRowArrived(next, "after the kill")
        assertOldEmpty("after the kill")
    }

    /** Killed after the read-back, before any removal. */
    @Test
    fun killedAfterTheReadBackTheNextLaunchRemovesTheOldKeys() {
        plantAll()
        assertFailsWith<Killed> { rig.open { if (it == "verified") throw Killed(it) } }
        assertEquals(rows.size, oldKeysPresent(rig.old).size)
        assertEveryRowArrived(rig.open(), "after the kill")
        assertOldEmpty("after the kill")
    }

    /** Half moved: killed after three old keys were removed. */
    @Test
    fun killedHalfWayThroughTheRemovalTheNextLaunchFinishesIt() {
        plantAll()
        assertFailsWith<Killed> { rig.open { if (it == "removed:3") throw Killed(it) } }
        assertEquals(rows.size - 3, oldKeysPresent(rig.old).size, "three removed before the kill")
        assertEveryRowArrived(rig.open(), "after the kill")
        assertOldEmpty("after the kill")
    }

    /** The write fails: the old keys are all kept, the values held; the next launch moves again. */
    @Test
    fun aFailedWriteKeepsEveryOldKeyAndTheNextLaunchMovesAgain() {
        plantAll()
        rig.io.failWrites = true
        val store = rig.open()
        assertEquals(rows.size, oldKeysPresent(rig.old).size, "an old key removed without a file")
        assertFalse(rig.fileExists())
        assertEquals("DARK", store.string("app_theme.mode"), "the moved values are held")
        rig.io.failWrites = false
        val next = rig.open()
        assertEveryRowArrived(next, "the second move")
        assertOldEmpty("the second move")
    }

    /** The file reads back other than written: removed, the old keys kept, the next launch moves again. */
    @Test
    fun aReadBackThatDiffersRemovesTheFileAndKeepsTheOldKeys() {
        plantAll()
        rig.io.readInstead = encodeSettings(mapOf("app_theme.mode" to SettingValue.Text("LIGHT")))
        rig.open()
        assertFalse(rig.fileExists(), "the file that did not read back was kept")
        assertEquals(rows.size, oldKeysPresent(rig.old).size)
        rig.io.readInstead = null
        assertEveryRowArrived(rig.open(), "the second move")
        assertOldEmpty("the second move")
    }

    /** After the move, an older build (a downgrade) writes to the old store; back on this build, the file wins. */
    @Test
    fun valuesAnOlderBuildWroteAfterTheMoveAreRemovedAndTheFileWins() {
        plantAll()
        rig.open()
        rig.old.setObject("LIGHT", "forager.theme.mode")
        rig.old.setBool(true, "record.end-failed.track-b")
        val back = rig.open()
        assertEquals("DARK", back.string("app_theme.mode"), "the old store's later value won")
        assertNull(back.boolean("record.end-failed.track-b"), "a later old flag was read")
        assertOldEmpty("after the downgrade")
        assertTrue(rig.logged.any { it.contains("the settings file wins") }, "logged: ${rig.logged}")
    }

    /** The phone's protected data not yet available: nothing carried or removed, the file not made. */
    @Test
    fun beforeTheFirstUnlockNothingIsMovedOrRemoved() {
        plantAll()
        rig.locked = true
        val store = rig.open()
        assertEquals(rows.size, oldKeysPresent(rig.old).size)
        assertFalse(rig.fileExists())
        assertNull(store.string("app_theme.mode"))
        rig.locked = false
        store.retry()
        assertEveryRowArrived(store, "after the unlock")
        assertOldEmpty("after the unlock")
    }
}
