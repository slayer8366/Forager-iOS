package com.zynergylabs.forager.app.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File
import kotlinx.coroutines.Dispatchers
import java.nio.file.Path

// ForagerDatabaseTest's platform half on the JVM (probe B2's Platform.jvm.kt, e7e83eb).
private val dir: File by lazy { kotlin.io.path.createTempDirectory("shared-db").toFile() }

actual fun freshDatabasePath(name: String): String {
    val f = File(dir, name)
    listOf("", "-wal", "-shm", "-journal").forEach { File(f.path + it).delete() }
    return f.absolutePath
}

actual fun migrationHelper(schemaDir: String, databasePath: String): MigrationTestHelper =
    MigrationTestHelper(
        schemaDirectoryPath = Path.of(schemaDir),
        databasePath = Path.of(databasePath),
        driver = BundledSQLiteDriver(),
        databaseClass = ForagerDatabase::class,
    )

// The iOS app's settings (app/src/iosDatabase/kotlin), with the JVM's bundled driver; Dispatchers.IO is the JVM's own.
actual fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase> =
    Room.databaseBuilder<ForagerDatabase>(name = path, factory = { ForagerDatabaseConstructor.initialize() })
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(*ForagerDatabase.ALL_MIGRATIONS)

actual fun platformName(): String = "jvm"

/** The JVM tests run androidx's bundled SQLite (there is no system driver on the JVM; the JVM is not the app). */
actual fun expectedSqlite(): Pair<String, String?> = BUNDLED_SQLITE_VERSION to null

actual fun forbiddenSqliteSourceIdPrefixes(): List<String> = emptyList()
