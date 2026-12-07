package com.zynergylabs.forager.app.data.local

import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.NativeSQLiteDriver
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CFunction
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.invoke
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.toKString
import platform.Foundation.NSFileManager
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.posix.RTLD_NOW
import platform.posix.dlerror
import platform.posix.dlopen
import platform.posix.dlsym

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
        driver = NativeSQLiteDriver(), // iOS's own SQLite, as the app (RECORD -322)
        databaseClass = ForagerDatabase::class,
        databaseFactory = { ForagerDatabaseConstructor.initialize() },
    )

/** The app's own builder (app/src/iosDatabase/kotlin, compiled into this test source set; RECORD -272). */
actual fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase> = foragerDatabaseBuilder(path)

/** "iosSimulatorArm64" only where the simulator's own variable is set, so a line printed elsewhere cannot claim it. */
actual fun platformName(): String =
    if (NSProcessInfo.processInfo.environment["SIMULATOR_UDID"] != null) "iosSimulatorArm64" else "ios (no SIMULATOR_UDID)"

/**
 * iOS's own SQLite, read from `/usr/lib/libsqlite3.dylib` opened by path (RECORD -322): `dlsym` on that handle finds the
 * library's own `sqlite3_libversion` and `sqlite3_sourceid`, whatever SQLite this test binary carries, so a Room connection
 * on a bundled copy cannot match it.
 */
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual fun expectedSqlite(): Pair<String, String?> {
    val handle = checkNotNull(dlopen("/usr/lib/libsqlite3.dylib", RTLD_NOW)) { "dlopen of iOS's libsqlite3: ${dlerror()?.toKString()}" }
    fun text(name: String): String {
        val f = checkNotNull(dlsym(handle, name)) { "no $name in iOS's libsqlite3" }.reinterpret<CFunction<() -> CPointer<ByteVar>?>>()
        return checkNotNull(f()) { "$name returned null" }.toKString()
    }
    return text("sqlite3_libversion") to text("sqlite3_sourceid")
}

actual fun forbiddenSqliteSourceIdPrefixes(): List<String> = listOf(BUNDLED_SQLITE_SOURCE_ID_PREFIX, MAPLIBRE_SQLITE_SOURCE_ID_PREFIX)
