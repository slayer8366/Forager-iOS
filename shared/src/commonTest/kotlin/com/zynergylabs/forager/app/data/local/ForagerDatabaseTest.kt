package com.zynergylabs.forager.app.data.local

import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.room3.useReaderConnection
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

/** A fresh database path in the platform's temporary folder, any old file and its journals removed. */
expect fun freshDatabasePath(name: String): String

/** MigrationTestHelper's constructor differs per platform (java.nio.Path on the JVM, String on native). */
expect fun migrationHelper(schemaDir: String, databasePath: String): MigrationTestHelper

/** Room's builder for a file database, with the generated constructor. */
expect fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase>

expect fun platformName(): String

/** Android's identity hash for version 24: Forager's app/schemas/.../24.json at 7f5e50e50 (its `identityHash`). */
const val ANDROID_IDENTITY_HASH_24 = "e8c001f1a8a70ffbc9b34c7818d045c5"

/** Android's identity hash for version 4: Forager's 4.json at 7f5e50e50. */
const val ANDROID_IDENTITY_HASH_4 = "b72e6fa12fdcbd79e9526e3ca760683d"

/**
 * The shared database from Forager's own classes (the fetched commonMain at the pin, not copies), on the JVM and on the
 * iOS simulator (dispatch 2026-12-03-shared-database-ios; RECORD -269). Probe B2's three tests (Forager-iOS e7e83eb,
 * SchemaProbeTest), moved from its copies to the fetched `ForagerDatabase`, `ForagerDatabaseConstructor` and
 * `ForagerDatabase.ALL_MIGRATIONS`. Each prints a `DB` line with what it read, so the log and the XML carry the values.
 */
class ForagerDatabaseTest {
    private fun builder(path: String): RoomDatabase.Builder<ForagerDatabase> =
        roomBuilder(path).setDriver(BundledSQLiteDriver()).setQueryCoroutineContext(Dispatchers.Default)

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
        val db = builder(freshDatabasePath("shared-db-fresh.db")).build()
        val (version, hash) = db.versionAndHash()
        db.close()
        println("DB ${platformName()} fresh: user_version=$version identity_hash=$hash")
        assertEquals(24L, version)
        assertEquals(ANDROID_IDENTITY_HASH_24, hash)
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
     * migrations registered. Room runs them, validates with the generated code's expectations, then writes the generated
     * identity hash.
     */
    @Test
    fun generatedDatabaseOpensAVersion4FileThroughAll21Migrations() = runTest {
        val path = freshDatabasePath("shared-db-open.db")
        val helper = migrationHelper(FORAGER_SCHEMA_DIR, path)
        helper.createDatabase(4).close()
        val db = builder(path).addMigrations(*ForagerDatabase.ALL_MIGRATIONS).build()
        val (version, hash) = db.versionAndHash()
        db.close()
        println("DB ${platformName()} room-open migrated: user_version=$version identity_hash=$hash")
        assertEquals(24L, version)
        assertEquals(ANDROID_IDENTITY_HASH_24, hash)
    }
}
