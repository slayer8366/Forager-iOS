package com.zynergylabs.forager.app.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * How the iOS app opens Forager's shared database (RECORD -272; from -322, the owner: "Switch to iOS's SQLite"): Room's
 * builder for a file at [path], with Room's native driver over iOS's own libsqlite3 (linked with -lsqlite3; no SQLite is
 * compiled into the app), Room's I/O dispatcher for queries, and every registered migration, as Android's builder
 * registers them.
 *
 * One file, compiled twice: into the app (app/build.gradle.kts, iosMain) and into :shared's iOS tests
 * (shared/build.gradle.kts, iosTest), so the simulator tests open the database exactly as the app will. Nothing in the app
 * calls it yet; it is public, so it is in the framework's header and kept in its binary with the driver it names.
 */
fun foragerDatabaseBuilder(path: String): RoomDatabase.Builder<ForagerDatabase> =
    Room.databaseBuilder<ForagerDatabase>(name = path, factory = { ForagerDatabaseConstructor.initialize() })
        .setDriver(BundledSQLiteDriver()) // PLANT (RECORD -322): the bundled driver put back
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(*ForagerDatabase.ALL_MIGRATIONS)
