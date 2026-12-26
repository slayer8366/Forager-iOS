package com.zynergylabs.forager.app.settings

import platform.Foundation.NSUserDefaults

/** How a value was read from `NSUserDefaults` before the move: exactly as its store class read it (so nothing changes meaning). */
internal enum class OldKind {
    /** `objectForKey` taken only if it is text (Night Mode: `night/UserDefaultsAppThemePreferences.kt:17-20` at 9873677). */
    TEXT_ONLY,

    /** `stringForKey` (the map type: `frame/UserDefaultsMapTypeChoice.kt:12` at 9873677). */
    STRING,

    /** `boolForKey`, when `objectForKey` is not null. */
    BOOL,

    /** `integerForKey`, when `objectForKey` is not null. */
    INTEGER,

    /** `doubleForKey`, when `objectForKey` is not null. */
    DOUBLE,
}

/** One row of the carry-over: the old key, the key in the file, how the old value is read, and why the new name. */
internal data class CarriedKey(val old: String, val new: String, val kind: OldKind, val source: String)

/**
 * The one table from old key to new key (seam S2): Android's key wherever the meaning is Android's, cited at Forager pre-main
 * 88cea1aa5 (`app/src/main/java/com/zynergylabs/forager/app/data/repository/`); the iPhone's own key where it is not
 * confirmed the same (the landscape cluster) or Android has none (the two record flags). Every row is tested
 * (`SettingsCarryOverTest`). The keys at the left are those of 9873677's store classes.
 */
internal val CARRY_OVER_TABLE: List<CarriedKey> = listOf(
    // 1. Night Mode. Android: app_theme.mode, DataStoreAppThemePreferenceRepository.kt:58; the same enum names (LIGHT, DARK,
    // SYSTEM_DEFAULT), Android domain/model/AppThemeMode.kt:13-17 and the iPhone's night/AppThemeMode.kt:9-12.
    CarriedKey("forager.theme.mode", "app_theme.mode", OldKind.TEXT_ONLY, "DataStoreAppThemePreferenceRepository.kt:58"),
    // 2, 3. The sundown watch. Android: DataStoreSundownPreferencesRepository.kt:65, :66; minutes, and on/off.
    CarriedKey("forager.sundown.darknessMarginMinutes", "sundown.darkness_margin_minutes", OldKind.INTEGER, "DataStoreSundownPreferencesRepository.kt:65"),
    CarriedKey("forager.sundown.alertsEnabled", "sundown.alerts_enabled", OldKind.BOOL, "DataStoreSundownPreferencesRepository.kt:66"),
    // 4. The off-track reminder. Android: DataStoreOffTrackReminderPreferenceRepository.kt:80.
    CarriedKey("forager.offTrack.reminderEnabled", "off_track_reminder.enabled", OldKind.BOOL, "DataStoreOffTrackReminderPreferenceRepository.kt:80"),
    // 5. The map type: already Android's key (BasemapKeyTrailStreetMigration.kt:10), the same stored words (frame/MapTypes.kt:24-29).
    CarriedKey("map.basemap", "map.basemap", OldKind.STRING, "BasemapKeyTrailStreetMigration.kt:10"),
    // 6, 7. The cluster in portrait: on the left, and its height in dp from the centred rest. Android:
    // DataStoreMapPreferencesRepository.kt:223 (portrait_left), :224 (portrait_offset_dp; Android a float, here a double, as before).
    CarriedKey("frame.cluster.portrait.onLeft", "map.icon_cluster.portrait_left", OldKind.BOOL, "DataStoreMapPreferencesRepository.kt:223"),
    CarriedKey("frame.cluster.portrait.offsetDp", "map.icon_cluster.portrait_offset_dp", OldKind.DOUBLE, "DataStoreMapPreferencesRepository.kt:224"),
    // 8, 9. The cluster in landscape: the iPhone's own keys stay (S2). Android's are landscape_port_side and
    // landscape_offset_dp (:225, :226), measured on the punch-hole side (Android domain/MapIconClusterPlacementRepository.kt:26,
    // :30-31); the iPhone's is on the left in both landscapes (RECORD -363). Not confirmed the same, so not renamed.
    CarriedKey("frame.cluster.landscape.onLeft", "frame.cluster.landscape.onLeft", OldKind.BOOL, "the iPhone's own (S2)"),
    CarriedKey("frame.cluster.landscape.offsetDp", "frame.cluster.landscape.offsetDp", OldKind.DOUBLE, "the iPhone's own (S2)"),
    // 10-12. The last offline area picked. Android: DataStoreMapPreferencesRepository.kt:214, :215, :216.
    CarriedKey("offlinePicker.lastLat", "offline_map.last_picked_lat", OldKind.DOUBLE, "DataStoreMapPreferencesRepository.kt:214"),
    CarriedKey("offlinePicker.lastLng", "offline_map.last_picked_lng", OldKind.DOUBLE, "DataStoreMapPreferencesRepository.kt:215"),
    CarriedKey("offlinePicker.lastRadiusKm", "offline_map.last_picked_radius_km", OldKind.INTEGER, "DataStoreMapPreferencesRepository.kt:216"),
    // 13. W6 shown once (record/RecordScreenController.kt:455). No Android key: the iPhone's own.
    CarriedKey("record.w6-shown", "record.w6-shown", OldKind.BOOL, "the iPhone's own (no Android key)"),
)

/**
 * 14. A track whose end could not be written (record/EndRetries.kt:99: `record.end-failed.<trackId>`), one key per track, so
 * not in the table: every old key with this prefix is carried under the same name. No Android key: the iPhone's own.
 */
internal const val END_FAILED_PREFIX = "record.end-failed."

/** The old key's value as its 9873677 store class read it; null when nothing usable is stored (that class's default). */
internal fun readOld(defaults: NSUserDefaults, key: String, kind: OldKind): SettingValue? {
    val stored = defaults.objectForKey(key) ?: return null
    return when (kind) {
        OldKind.TEXT_ONLY -> (stored as? String)?.let { SettingValue.Text(it) }
        OldKind.STRING -> defaults.stringForKey(key)?.let { SettingValue.Text(it) }
        OldKind.BOOL -> SettingValue.Flag(defaults.boolForKey(key))
        OldKind.INTEGER -> SettingValue.Whole(defaults.integerForKey(key))
        OldKind.DOUBLE -> SettingValue.Real(defaults.doubleForKey(key))
    }
}

/** The old end-failed flags' keys present in [defaults] (its app domain and the global ones; only this prefix is taken). */
internal fun oldEndFailedKeys(defaults: NSUserDefaults): List<String> =
    defaults.dictionaryRepresentation().keys.mapNotNull { it as? String }.filter { it.startsWith(END_FAILED_PREFIX) }.sorted()

/** Every old key that is still in [defaults]: what the move has yet to remove. */
internal fun oldKeysPresent(defaults: NSUserDefaults): List<String> =
    CARRY_OVER_TABLE.map { it.old }.filter { defaults.objectForKey(it) != null } + oldEndFailedKeys(defaults)

/** What the old store holds, under the new keys: the carry-over's values, and the old keys they came from. */
internal data class OldValues(val values: Map<String, SettingValue>, val oldKeys: List<String>, val notCarried: List<String>)

internal fun collectOld(defaults: NSUserDefaults): OldValues {
    val values = mutableMapOf<String, SettingValue>()
    val oldKeys = mutableListOf<String>()
    val notCarried = mutableListOf<String>()
    CARRY_OVER_TABLE.forEach { row ->
        if (defaults.objectForKey(row.old) == null) return@forEach
        oldKeys += row.old
        val value = readOld(defaults, row.old, row.kind)
        // A value its class would have read as its default (Night Mode's non-text value): not carried, and removed with the
        // rest, so it reads as that default still.
        if (value == null) notCarried += row.old else values[row.new] = value
    }
    oldEndFailedKeys(defaults).forEach { key ->
        oldKeys += key
        values[key] = SettingValue.Flag(defaults.boolForKey(key))
    }
    return OldValues(values, oldKeys, notCarried)
}
