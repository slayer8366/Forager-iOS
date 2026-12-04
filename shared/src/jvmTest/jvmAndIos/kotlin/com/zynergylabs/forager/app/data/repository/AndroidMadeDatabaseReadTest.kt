package com.zynergylabs.forager.app.data.repository

import androidx.room3.useReaderConnection
import com.zynergylabs.forager.app.data.local.FORAGER_FIXTURE_PATH
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.freshDatabasePath
import com.zynergylabs.forager.app.data.local.platformName
import com.zynergylabs.forager.app.data.local.roomBuilder
import com.zynergylabs.forager.app.domain.TIMESTAMP_MILLIS_NON_ZERO_RULE
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * The shared repositories (Forager's RoomTrackRepository and RoomWaypointRepository, fetched at the pin) on the JVM and the
 * iOS simulator (dispatch 2026-12-04-repositories-ios-build; RECORD -288, -291).
 *
 * Not in commonTest: from Forager pre-main 163efcecd, [AndroidMadeDatabase.write] takes a `java.io.File`, which common code
 * cannot name. This folder (src/jvmTest/jvmAndIos) is compiled into jvmTest and into iosTest (shared/build.gradle.kts), so
 * each compiles it as platform code: the JDK's class on the JVM, iosTest's stand-in (src/iosTest/kotlin/java/io/File.kt)
 * on iOS. [copyDatabaseFile] and [readHeaderVersion] are each platform's own (DatabaseFiles.jvm.kt, DatabaseFiles.ios.kt).
 *
 * [AndroidMadeDatabase] is Forager's own file, byte for byte (its app/src/test copy at the pin; shared.yml compares it), so
 * the values written and expected here are Android's. [assertReadsBack] is Forager's `AndroidMadeDatabaseTest.assertReadsBack`
 * with JUnit's asserts made kotlin.test's and Android's builder made this platform's ([roomBuilder]: on iOS the app's own
 * `foragerDatabaseBuilder`). Each test prints a `REPO` line with what it read.
 */
class AndroidMadeDatabaseReadTest {

    /** Android's emulator wrote this file with Android's own SQLite; it is copied first, because a WAL database needs a writable folder. */
    @Test
    fun theEmulatorFixtureReadsBackThroughTheSharedRepositories() = runTest {
        val copy = freshDatabasePath("android-made-read.db")
        copyDatabaseFile(FORAGER_FIXTURE_PATH, copy)
        val stamp = readHeaderVersion(copy)
        assertReadsBack(copy, "fixture (written by SQLite $stamp)")
        assertEquals(3050006, stamp, "the fixture's header names the SQLite that last wrote it: the emulator's 3.50.6")
    }

    /**
     * The same values written here, through the same repositories, in the recorder's order; the database closed, opened
     * again, and read back as Android's file is. The point with milliseconds is stored and left out on the read.
     */
    @Test
    fun theSameValuesWrittenHereReadBackTheSame() = runTest {
        val path = freshDatabasePath("android-made-written.db")
        val database = roomBuilder(path).build()
        try {
            AndroidMadeDatabase.write(database, java.io.File(path))
        } finally {
            database.close()
        }
        assertReadsBack(path, "written here")
    }

    private suspend fun assertReadsBack(path: String, what: String) {
        val database = roomBuilder(path).build()
        try {
            val tracks = RoomTrackRepository(database.trackDao())
            val waypoints = RoomWaypointRepository(database.waypointDao())

            val walk = tracks.getById(AndroidMadeDatabase.WALK_ID).getOrThrow()
            val record = tracks.getFullRecord(AndroidMadeDatabase.WALK_ID).getOrThrow()
            val sqlite = database.sqliteVersion()
            println(
                "REPO ${platformName()} $what: sqlite_version=$sqlite walk points=${walk?.points?.size} " +
                    "excluded=${walk?.excludedPointCount} stored=${record.size} " +
                    "kept=${record.count { it.kept }} origin=${walk?.originWaypointId}",
            )

            assertEquals(AndroidMadeDatabase.walkAsRead, walk)
            assertEquals(AndroidMadeDatabase.openAsRead, tracks.getById(AndroidMadeDatabase.OPEN_ID).getOrThrow())
            assertEquals(
                (AndroidMadeDatabase.firstBatch + AndroidMadeDatabase.secondBatch).map {
                    if (it == AndroidMadeDatabase.withMilliseconds) {
                        TrackPointRecord(it, kept = false, excludedByRule = TIMESTAMP_MILLIS_NON_ZERO_RULE)
                    } else {
                        TrackPointRecord(it, kept = true)
                    }
                },
                record,
            )
            assertEquals(
                listOf(AndroidMadeDatabase.origin, AndroidMadeDatabase.end),
                waypoints.getForTrack(AndroidMadeDatabase.WALK_ID).getOrThrow(),
            )
            assertEquals(AndroidMadeDatabase.origin, waypoints.getById(AndroidMadeDatabase.origin.id).getOrThrow())
            assertEquals(AndroidMadeDatabase.loose, waypoints.getById(AndroidMadeDatabase.loose.id).getOrThrow())
            assertEquals(3, waypoints.getAll().getOrThrow().size)
            assertTrue(tracks.endIfOpen(AndroidMadeDatabase.OPEN_ID, AndroidMadeDatabase.WALK_ENDED_AT).getOrThrow())
            assertFalse(tracks.endIfOpen(AndroidMadeDatabase.WALK_ID, AndroidMadeDatabase.WALK_ENDED_AT).getOrThrow())
        } finally {
            database.close()
        }
    }

    private suspend fun ForagerDatabase.sqliteVersion(): String =
        useReaderConnection { c -> c.usePrepared("SELECT sqlite_version()") { it.step(); it.getText(0) } }
}
