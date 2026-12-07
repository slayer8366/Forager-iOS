package com.zynergylabs.forager.app.data.local

import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.room3.useReaderConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** A fresh database path in the platform's temporary folder, any old file and its journals removed. */
expect fun freshDatabasePath(name: String): String

/** MigrationTestHelper's constructor differs per platform (java.nio.Path on the JVM, String on native). */
expect fun migrationHelper(schemaDir: String, databasePath: String): MigrationTestHelper

/**
 * Room's builder for a file database, configured in full: driver, query context and the 21 migrations. On iOS it is the
 * app's own `foragerDatabaseBuilder` (app/src/iosDatabase/kotlin; RECORD -272); on the JVM the same settings with the JVM's
 * bundled driver.
 */
expect fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase>

expect fun platformName(): String

/** Android's identity hash for version 24: Forager's app/schemas/.../24.json at 7f5e50e50 (its `identityHash`). */
const val ANDROID_IDENTITY_HASH_24 = "e8c001f1a8a70ffbc9b34c7818d045c5"

/**
 * The SQLite of androidx.sqlite:sqlite-bundled 2.7.1 (its libandroidXBundledSqlite.a's source id, 2025-06-06): the JVM tests'
 * driver. Until RECORD -322 the iOS app shipped it too; from -322 (the owner: "Switch to iOS's SQLite") the app runs iOS's
 * own, whose version varies with the iOS version, so on iOS the expected values are read from iOS's library itself.
 */
const val BUNDLED_SQLITE_VERSION = "3.50.1"

/** The date and time that open the source ids of androidx's bundled SQLite (3.50.1) and MapLibre Native's own (3.45.3). */
const val BUNDLED_SQLITE_SOURCE_ID_PREFIX = "2025-06-06 14:52:32 "
const val MAPLIBRE_SQLITE_SOURCE_ID_PREFIX = "2024-04-15 13:34:05 "

/**
 * The SQLite Room must be running through [roomBuilder], as (version, source id or null when not compared), read
 * independently of Room's connection: on the JVM the bundled driver's version; on iOS `sqlite3_libversion()` and
 * `sqlite3_sourceid()` of `/usr/lib/libsqlite3.dylib`, opened by path (RECORD -322).
 */
expect fun expectedSqlite(): Pair<String, String?>

/** Source-id prefixes Room's SQLite must not have here: on iOS the bundled and MapLibre's copies; none on the JVM. */
expect fun forbiddenSqliteSourceIdPrefixes(): List<String>

/** Android's identity hash for version 4: Forager's 4.json at 7f5e50e50. */
const val ANDROID_IDENTITY_HASH_4 = "b72e6fa12fdcbd79e9526e3ca760683d"

/**
 * The shared database from Forager's own classes (the fetched commonMain at the pin, not copies), on the JVM and on the
 * iOS simulator (dispatch 2026-12-03-shared-database-ios; RECORD -269). Probe B2's three tests (Forager-iOS e7e83eb,
 * SchemaProbeTest), moved from its copies to the fetched `ForagerDatabase`, `ForagerDatabaseConstructor` and
 * `ForagerDatabase.ALL_MIGRATIONS`. Each prints a `DB` line with what it read, so the log and the XML carry the values.
 */
class ForagerDatabaseTest {
    private suspend fun ForagerDatabase.versionAndHash(): Pair<Long, String> = useReaderConnection { c ->
        val v = c.usePrepared("PRAGMA user_version") { it.step(); it.getLong(0) }
        val h = c.usePrepared("SELECT identity_hash FROM room_master_table WHERE id = 42") { it.step(); it.getText(0) }
        v to h
    }

    private fun SQLiteConnection.versionAndHash(): Pair<Long, String> {
        val v = prepare("PRAGMA user_version").use { it.step(); it.getLong(0) }
        val h = prepare("SELECT identity_hash FROM room_master_table WHERE id = 42").use { it.step(); it.getText(0) }
        return v to h
    }

    /** Room creates a new database from the generated code: the hash it writes is the generated one. */
    @Test
    fun freshDatabaseHasVersion24AndAndroidsIdentityHash() = runTest {
        val db = roomBuilder(freshDatabasePath("shared-db-fresh.db")).build()
        val (version, hash) = db.versionAndHash()
        val sqlite = db.useReaderConnection { c -> c.usePrepared("SELECT sqlite_version()") { it.step(); it.getText(0) } }
        val sourceId = db.useReaderConnection { c -> c.usePrepared("SELECT sqlite_source_id()") { it.step(); it.getText(0) } }
        db.close()
        val (wantVersion, wantSourceId) = expectedSqlite()
        println("DB ${platformName()} fresh: user_version=$version identity_hash=$hash sqlite_version=$sqlite sqlite_source_id=$sourceId expected_version=$wantVersion expected_source_id=$wantSourceId")
        assertEquals(24L, version)
        assertEquals(ANDROID_IDENTITY_HASH_24, hash)
        assertEquals(wantVersion, sqlite, "Room's SQLite version")
        if (wantSourceId != null) assertEquals(wantSourceId, sourceId, "Room's SQLite source id")
        forbiddenSqliteSourceIdPrefixes().forEach {
            assertTrue(!sourceId.startsWith(it), "Room's SQLite is a bundled copy (source id $sourceId), not iOS's")
        }
    }

    /**
     * Room's MigrationTestHelper: a database created at version 4 from Forager's 4.json, migrated through the 21
     * registered migrations, validated against Forager's 24.json (every table, column, index and primary key).
     */
    @Test
    fun version4MigratesThroughAll21MigrationsAndValidatesAgainst24Json() = runTest {
        assertEquals(21, ForagerDatabase.ALL_MIGRATIONS.size)
        val path = freshDatabasePath("shared-db-helper.db")
        val helper = migrationHelper(FORAGER_SCHEMA_DIR, path)
        // The helper's own cleanup is finished() on native and a protected JUnit TestWatcher hook on the JVM, so the
        // connections it returns are closed here instead (as probe B2).
        val opened = mutableListOf<SQLiteConnection>()
        try {
            val v4 = helper.createDatabase(4).also { opened += it }
            val (startVersion, startHash) = v4.versionAndHash()
            println("DB ${platformName()} helper created: user_version=$startVersion identity_hash=$startHash")
            assertEquals(4L, startVersion)
            assertEquals(ANDROID_IDENTITY_HASH_4, startHash)
            // A row at version 4, to see it come through the 21 steps.
            v4.execSQL("INSERT INTO `planned_trips` (`id`, `name`, `lat`, `lng`, `date`) VALUES ('t1', 'A made-up trip', 1.5, 2.5, '2026-12-03')")
            val migrated = helper.runMigrationsAndValidate(24, ForagerDatabase.ALL_MIGRATIONS.toList()).also { opened += it }
            val (version, hash) = migrated.versionAndHash()
            val trip = migrated.prepare("SELECT `name`, `date` FROM `planned_trips` WHERE `id` = 't1'").use {
                it.step(); it.getText(0) + "|" + it.getText(1)
            }
            println("DB ${platformName()} helper migrated: user_version=$version identity_hash=$hash trip=$trip")
            assertEquals(24L, version)
            assertEquals(ANDROID_IDENTITY_HASH_24, hash)
            assertEquals("A made-up trip|2026-12-03", trip)
        } finally {
            opened.forEach { it.close() }
        }
    }

    /**
     * Room's own open path: a version-4 file from Forager's 4.json, opened by the generated database with the 21
     * migrations registered (by [roomBuilder]; on iOS the app's builder). Room runs them, validates with the generated code's expectations, then writes the generated
     * identity hash.
     */
    @Test
    fun generatedDatabaseOpensAVersion4FileThroughAll21Migrations() = runTest {
        val path = freshDatabasePath("shared-db-open.db")
        val helper = migrationHelper(FORAGER_SCHEMA_DIR, path)
        helper.createDatabase(4).close()
        val db = roomBuilder(path).build()
        val (version, hash) = db.versionAndHash()
        db.close()
        println("DB ${platformName()} room-open migrated: user_version=$version identity_hash=$hash")
        assertEquals(24L, version)
        assertEquals(ANDROID_IDENTITY_HASH_24, hash)
    }
}
