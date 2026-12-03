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

/** A fresh database path (any old file removed). */
expect fun freshDatabasePath(name: String): String

/** MigrationTestHelper's constructor differs per platform (java.nio.Path on the JVM, String on native). */
expect fun migrationHelper(schemaDir: String, databasePath: String): MigrationTestHelper

expect fun platformName(): String

/** Android's identity hash for version 24, from Forager's app/schemas/.../24.json at d4475197b. */
const val ANDROID_IDENTITY_HASH_24 = "e8c001f1a8a70ffbc9b34c7818d045c5"

/** Android's identity hash for version 4, from Forager's 4.json at d4475197b. */
const val ANDROID_IDENTITY_HASH_4 = "b72e6fa12fdcbd79e9526e3ca760683d"

class SchemaProbeTest {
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
    fun generatedIdentityHashForVersion24IsAndroids() = runTest {
        val db = builder(freshDatabasePath("probe-fresh.db")).build()
        val (version, hash) = db.versionAndHash()
        db.close()
        println("PROBE ${platformName()} fresh: user_version=$version identity_hash=$hash")
        assertEquals(24L, version)
        assertEquals(ANDROID_IDENTITY_HASH_24, hash)
    }

    /**
     * Room's MigrationTestHelper: a database created at version 4 from Forager's 4.json, migrated through all 21 steps,
     * validated against Forager's 24.json (every table, column, index and primary key).
     */
    @Test
    fun version4MigratesThroughAll21StepsAndValidatesAgainstAndroids24Json() = runTest {
        val path = freshDatabasePath("probe-helper.db")
        val helper = migrationHelper(ANDROID_SCHEMA_DIR, path)
        // The helper's own cleanup is finished() on native and a protected JUnit TestWatcher hook on the JVM, so the
        // connections it returns are closed here instead.
        val opened = mutableListOf<SQLiteConnection>()
        try {
            val v4 = helper.createDatabase(4).also { opened += it }
            val (startVersion, startHash) = v4.versionAndHash()
            println("PROBE ${platformName()} helper created: user_version=$startVersion identity_hash=$startHash")
            assertEquals(4L, startVersion)
            assertEquals(ANDROID_IDENTITY_HASH_4, startHash)
            // A row at version 4, to see it come through the 21 steps.
            v4.execSQL("INSERT INTO `planned_trips` (`id`, `name`, `lat`, `lng`, `date`) VALUES ('t1', 'A made-up trip', 1.5, 2.5, '2026-12-02')")
            val migrated = helper.runMigrationsAndValidate(24, ALL_MIGRATIONS.toList()).also { opened += it }
            val (version, hash) = migrated.versionAndHash()
            val trip = migrated.prepare("SELECT `name`, `date` FROM `planned_trips` WHERE `id` = 't1'").use {
                it.step(); it.getText(0) + "|" + it.getText(1)
            }
            println("PROBE ${platformName()} helper migrated: user_version=$version identity_hash=$hash trip=$trip")
            assertEquals(24L, version)
            assertEquals(ANDROID_IDENTITY_HASH_24, hash)
            assertEquals("A made-up trip|2026-12-02", trip)
        } finally {
            opened.forEach { it.close() }
        }
    }

    /**
     * Room's own open path: a version-4 file from Forager's 4.json, opened by the generated database with the 21
     * migrations registered. Room runs them, then validates with the generated code's expectations, then writes the
     * generated identity hash.
     */
    @Test
    fun generatedDatabaseOpensAVersion4FileThroughAll21Migrations() = runTest {
        val path = freshDatabasePath("probe-open.db")
        val helper = migrationHelper(ANDROID_SCHEMA_DIR, path)
        helper.createDatabase(4).close()
        val db = builder(path).addMigrations(*ALL_MIGRATIONS).build()
        val (version, hash) = db.versionAndHash()
        db.close()
        println("PROBE ${platformName()} room-open migrated: user_version=$version identity_hash=$hash")
        assertEquals(24L, version)
        assertEquals(ANDROID_IDENTITY_HASH_24, hash)
    }
}

expect fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase>
