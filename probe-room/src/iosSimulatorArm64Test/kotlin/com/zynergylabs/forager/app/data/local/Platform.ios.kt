package com.zynergylabs.forager.app.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun freshDatabasePath(name: String): String {
    val path = NSTemporaryDirectory().trimEnd('/') + "/" + name
    val fm = NSFileManager.defaultManager
    listOf("", "-wal", "-shm", "-journal").forEach { fm.removeItemAtPath(path + it, null) }
    return path
}

actual fun migrationHelper(schemaDir: String, databasePath: String): MigrationTestHelper =
    MigrationTestHelper(
        schemaDirectoryPath = schemaDir,
        fileName = databasePath,
        driver = BundledSQLiteDriver(),
        databaseClass = ForagerDatabase::class,
        databaseFactory = { ForagerDatabaseConstructor.initialize() },
    )

actual fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase> =
    Room.databaseBuilder<ForagerDatabase>(name = path, factory = { ForagerDatabaseConstructor.initialize() })

actual fun platformName(): String = "iosSimulatorArm64"
