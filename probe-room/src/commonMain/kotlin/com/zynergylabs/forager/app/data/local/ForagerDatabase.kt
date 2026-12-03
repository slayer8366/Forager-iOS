package com.zynergylabs.forager.app.data.local

import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor

/**
 * Probe B only (dispatch 2026-12-02-step1-probes; RECORD -253); under Room 3.0 for probe B2 (RECORD -259), only the
 * imports changed (androidx.room3). Not a copy: written by hand from Forager's
 * `ForagerDatabase.kt` at d4475197b, keeping the `@Database` annotation's entity list (same order), `version = 24` and
 * `exportSchema = true`. Left out: the Android `create`/`openForRestore` builders (Context, BuildConfig) and the eight DAO
 * accessors, which Room does not need to generate the schema. Added: `@ConstructedBy`, which Room requires for a
 * non-Android target.
 */
@Database(
    entities = [
        PlannedTripEntity::class,
        CachedSearchEntity::class,
        MushroomLogEntryEntity::class,
        LogPhotoEntity::class,
        LogEntryPhotoCrossRef::class,
        TrackEntity::class,
        TrackPointEntity::class,
        WaypointEntity::class,
        OfflineRegionEntity::class,
        CartographyEntryEntity::class,
        CartographyEntryTrackRefEntity::class,
        CartographyEntryWaypointRefEntity::class,
        CartographyEntryOfflineRegionRefEntity::class,
        CartographyEntryFindRefEntity::class,
        CartographyEntryPhotoRefEntity::class,
        CartographyEntryTrackPathEntity::class,
        PlannedTripRouteStopEntity::class,
        PlannedTripRouteLegEntity::class,
    ],
    version = 24,
    exportSchema = true,
)
@ConstructedBy(ForagerDatabaseConstructor::class)
abstract class ForagerDatabase : RoomDatabase()

/** Room's KSP processor writes the `actual` for each target. */
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object ForagerDatabaseConstructor : RoomDatabaseConstructor<ForagerDatabase> {
    override fun initialize(): ForagerDatabase
}

/** Forager's `ForagerDatabase.ALL_MIGRATIONS`, same order (there `internal val` in the companion). */
val ALL_MIGRATIONS = arrayOf(
    MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9,
    MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15,
    MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21,
    MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24,
)
