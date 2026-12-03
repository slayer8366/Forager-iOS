package com.zynergylabs.forager.app.data.local

import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory

// ForagerDatabaseTest's platform half on iOS (probe B2's Platform.ios.kt, e7e83eb); iosTest, so both iOS targets have it.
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

/** The app's own builder (app/src/iosDatabase/kotlin, compiled into this test source set; RECORD -272). */
actual fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase> = foragerDatabaseBuilder(path)

/** "iosSimulatorArm64" only where the simulator's own variable is set, so a line printed elsewhere cannot claim it. */
actual fun platformName(): String =
    if (NSProcessInfo.processInfo.environment["SIMULATOR_UDID"] != null) "iosSimulatorArm64" else "ios (no SIMULATOR_UDID)"
