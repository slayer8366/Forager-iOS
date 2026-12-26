package com.zynergylabs.forager.app.settings

import com.zynergylabs.forager.app.alert.IosOffTrackReminder
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.UserDefaultsMapTypeKeyStore
import com.zynergylabs.forager.app.offline.IosLastPick
import com.zynergylabs.forager.app.record.UserDefaultsOnceFlags
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The store classes the other test files do not cover, on the settings file (task item 3): their defaults, a value read back
 * across a restart, their clears; and the keys they write are the table's new keys, so what the move carries is what they read.
 */
class StoreClassesOnTheFileTest {
    private val rig = SettingsRig()

    @AfterTest
    fun dispose() = rig.dispose()

    @Test
    fun theOffTrackReminderIsOnUntilTurnedOffAndKeepsIt() {
        assertTrue(IosOffTrackReminder(rig.open()).enabledNow())
        IosOffTrackReminder(rig.open()).setEnabled(false)
        assertFalse(IosOffTrackReminder(rig.open()).enabledNow())
        assertEquals(SettingValue.Flag(false), rig.onDisk()?.get("off_track_reminder.enabled"))
    }

    @Test
    fun theMapTypeIsReadBackAndCleared() {
        val store = UserDefaultsMapTypeKeyStore(rig.open())
        assertNull(store.read())
        store.write("topographic")
        assertEquals("topographic", UserDefaultsMapTypeKeyStore(rig.open()).read())
        store.clear()
        assertNull(UserDefaultsMapTypeKeyStore(rig.open()).read())
    }

    @Test
    fun theOnceFlagsAreSetAndClearedByName() {
        val flags = UserDefaultsOnceFlags(rig.open())
        assertFalse(flags.isSet("record.w6-shown"))
        flags.set("record.w6-shown")
        flags.set("record.end-failed.t1")
        val again = UserDefaultsOnceFlags(rig.open())
        assertTrue(again.isSet("record.w6-shown"))
        assertTrue(again.isSet("record.end-failed.t1"))
        again.clear("record.end-failed.t1")
        assertFalse(UserDefaultsOnceFlags(rig.open()).isSet("record.end-failed.t1"))
    }

    /** Every key a store class writes is a new key of the table (or the end-failed prefix): the move and the reads agree. */
    @Test
    fun theKeysTheClassesWriteAreTheTablesNewKeys() {
        val store = rig.open()
        com.zynergylabs.forager.app.night.UserDefaultsAppThemePreferences(store).write(com.zynergylabs.forager.app.night.AppThemeMode.DARK)
        kotlinx.coroutines.test.runTest {
            com.zynergylabs.forager.app.alert.IosSundownPreferences(store).setDarknessMarginMinutes(30)
            com.zynergylabs.forager.app.alert.IosSundownPreferences(store).setAlertsEnabled(false)
        }
        IosOffTrackReminder(store).setEnabled(false)
        UserDefaultsMapTypeKeyStore(store).write("street")
        com.zynergylabs.forager.app.frame.UserDefaultsClusterPlacementStore(store).write(false, com.zynergylabs.forager.app.frame.ClusterPlacement(true, 1f))
        com.zynergylabs.forager.app.frame.UserDefaultsClusterPlacementStore(store).write(true, com.zynergylabs.forager.app.frame.ClusterPlacement(true, 1f))
        UserDefaultsOnceFlags(store).set("record.w6-shown")
        UserDefaultsOnceFlags(store).set("record.end-failed.t9")
        val written = rig.onDisk().orEmpty().keys
        val tableNew = CARRY_OVER_TABLE.map { it.new }.toSet()
        val lastPick = setOf("offline_map.last_picked_lat", "offline_map.last_picked_lng", "offline_map.last_picked_radius_km")
        assertEquals(tableNew - lastPick, written.filterNot { it.startsWith(END_FAILED_PREFIX) }.toSet())
        assertTrue("record.end-failed.t9" in written)
    }

    /** IosLastPick writes to the app's own store (IosSettings, the test host's file): read back, then put back as it was. */
    @Test
    fun theLastPickIsKeptUnderAndroidsKeysInTheAppsStore() {
        val before = listOf("offline_map.last_picked_lat", "offline_map.last_picked_lng").map { IosSettings.double(it) } +
            IosSettings.long("offline_map.last_picked_radius_km")?.toDouble()
        try {
            IosLastPick.save(Region(45.5, -122.25, 12))
            assertEquals(Region(45.5, -122.25, 12), IosLastPick.load())
            assertEquals(45.5, IosSettings.double("offline_map.last_picked_lat"))
            assertEquals(12L, IosSettings.long("offline_map.last_picked_radius_km"))
        } finally {
            IosSettings.putDouble("offline_map.last_picked_lat", before[0])
            IosSettings.putDouble("offline_map.last_picked_lng", before[1])
            IosSettings.putLong("offline_map.last_picked_radius_km", before[2]?.toLong())
        }
    }
}
