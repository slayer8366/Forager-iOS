package com.zynergylabs.forager.app.data.local

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import java.io.File
import java.nio.file.Path

private val dir: File by lazy { kotlin.io.path.createTempDirectory("probe-room").toFile() }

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

actual fun roomBuilder(path: String): RoomDatabase.Builder<ForagerDatabase> =
    Room.databaseBuilder<ForagerDatabase>(name = path, factory = { ForagerDatabaseConstructor.initialize() })

actual fun platformName(): String = "jvm"
