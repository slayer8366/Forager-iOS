package com.zynergylabs.forager.app.data

import androidx.room3.RoomDatabase
import androidx.room3.useWriterConnection
import androidx.sqlite.SQLiteConnection
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.foragerDatabaseBuilder
import com.zynergylabs.forager.app.data.repository.RoomTrackRepository
import com.zynergylabs.forager.app.data.repository.RoomWaypointRepository
import com.zynergylabs.forager.app.domain.TrackRepository
import com.zynergylabs.forager.app.domain.WaypointRepository
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * The iOS app's database and the shared repositories over it (dispatch 2026-12-04-repositories-ios-build; RECORD -288 to
 * -291), as Android's `AppContainer` builds `RoomTrackRepository(database.trackDao())` and
 * `RoomWaypointRepository(database.waypointDao())`. The repositories are Forager's own, in `:shared` (the owner, RECORD
 * -288: "Move them to :shared (Recommended)"); nothing here reads or writes a track itself.
 *
 * The file is `Library/Application Support/Database/forager.db` ([ForagerDatabase.DATABASE_NAME]): app data hidden from
 * the user (Apple's File System Programming Guide), in a folder of its own (the owner, RECORD -295: "Excluded subfolder
 * (Recommended)"). [open]:
 * 1. creates the folder if it is missing, then sets protection class C on it and excludes it from backup, before the
 *    database is first opened, so every file SQLite or Room creates in it is covered from the moment it exists;
 * 2. builds the database with the app's builder ([foragerDatabaseBuilder]) and a callback that, on every open, sets class C
 *    and the backup exclusion on every file in the folder as well;
 * 3. opens it at once, then sets both again on every file in the folder.
 * A file whose attribute cannot be set makes [open] throw; the database is closed first.
 */
class ForagerRepositories private constructor(
    val databasePath: String,
    val database: ForagerDatabase,
    /**
     * Every path (the folder, the database file and its companions) whose class-C call succeeded during [open], for the
     * simulator gate (report section 8.8; the class itself cannot be read back there).
     */
    internal val protectionSetOn: Set<String>,
) {
    val tracks: TrackRepository = RoomTrackRepository(database.trackDao())
    val waypoints: WaypointRepository = RoomWaypointRepository(database.waypointDao())

    fun close() = database.close()

    companion object {
        /** The database's own folder, inside `Library/Application Support`. */
        const val DATABASE_FOLDER = "Database"

        /** `Library/Application Support/Database/forager.db` in the app's container. */
        fun defaultDatabasePath(): String = applicationSupportFolder() + "/" + DATABASE_FOLDER + "/" + ForagerDatabase.DATABASE_NAME

        /** Opens the database at [databasePath] (the app's: [defaultDatabasePath]), creating its folder if it is missing. */
        suspend fun open(databasePath: String = defaultDatabasePath()): ForagerRepositories = open(databasePath, DatabaseFileCalls())

        /** [open] with the folder and file calls given; the simulator tests replace one at a time (the review's S2). */
        internal suspend fun open(databasePath: String, calls: DatabaseFileCalls): ForagerRepositories {
            val protectionSetOn = mutableSetOf<String>()
            val folder = databasePath.substringBeforeLast('/')
            createFolder(folder)
            calls.protect(folder, protectionSetOn)
            calls.excludeFolder(folder)
            val database = foragerDatabaseBuilder(databasePath)
                .addCallback(
                    object : RoomDatabase.Callback() {
                        override suspend fun onOpen(connection: SQLiteConnection) {
                            protectDatabaseFiles(databasePath, calls, protectionSetOn)
                        }
                    },
                )
                .build()
            try {
                // The first use opens the file; in WAL mode SQLite creates -wal and -shm then (inferred from its design).
                database.useWriterConnection { it.usePrepared("PRAGMA journal_mode") { s -> s.step() } }
                protectDatabaseFiles(databasePath, calls, protectionSetOn)
            } catch (e: Throwable) {
                database.close()
                throw e
            }
            return ForagerRepositories(databasePath, database, protectionSetOn.toSet())
        }

        @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
        private fun createFolder(folder: String) = memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val ok = NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = error.ptr)
            check(ok) { "could not create $folder: ${error.value?.localizedDescription}" }
        }

        @OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
        private fun applicationSupportFolder(): String = memScoped {
            val error = alloc<ObjCObjectVar<NSError?>>()
            val url = NSFileManager.defaultManager.URLForDirectory(
                directory = NSApplicationSupportDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = true,
                error = error.ptr,
            )
            checkNotNull(url?.path) { "no Application Support folder: ${error.value?.localizedDescription}" }
        }
    }
}
