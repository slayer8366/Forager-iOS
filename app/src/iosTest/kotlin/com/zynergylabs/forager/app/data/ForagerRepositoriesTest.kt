package com.zynergylabs.forager.app.data

import androidx.room3.useWriterConnection
import com.zynergylabs.forager.app.data.local.ForagerDatabase
import com.zynergylabs.forager.app.data.local.foragerDatabaseBuilder
import com.zynergylabs.forager.app.data.repository.RoomWaypointRepository
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileProtectionComplete
import platform.Foundation.NSFileProtectionKey
import platform.Foundation.NSFileProtectionNone
import platform.Foundation.NSNumber
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLFileProtectionComplete
import platform.Foundation.NSURLFileProtectionKey
import platform.Foundation.NSURLIsExcludedFromBackupKey

/**
 * The holder on the iOS simulator (dispatch 2026-12-04-repositories-ios-build; RECORD -288, -289, -291): a write through the
 * shared repositories, then the gate on the database file and its `-wal` and `-shm`:
 * - **excluded from backup** (the owner's privacy feature, RECORD -289), read back from each file;
 * - **protection class C**: the set call succeeded on each file (the holder's record). The class itself cannot be read
 *   back on the simulator (report section 8.3), so the planner's option (b): the URL resource value is printed as
 *   recorded, "constant on the simulator; not evidence", and the read-back is a device check.
 * Two controls, each with one of the two skipped, must each be refused by its own check and only by it. Every reading is
 * printed on a `FILES` line.
 */
@OptIn(ExperimentalForeignApi::class)
class ForagerRepositoriesTest {

    @Test
    fun theHoldersFilesAreClassCAndExcludedFromBackupAfterAWriteAndAgainAfterReopening() = runTest {
        val path = freshFolder("holder") + "/forager.db"
        var repositories = ForagerRepositories.open(path)
        try {
            repositories.tracks.create(Track(TRACK, "Walk", T0, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
            repositories.tracks.appendPoints(TRACK, listOf(point(0), point(1), point(2).copy(timestampEpochMillis = T0 + 2_183L))).getOrThrow()
            repositories.waypoints.save(ORIGIN).getOrThrow()
            repositories.tracks.setOriginWaypoint(TRACK, ORIGIN.id).getOrThrow()
            val read = checkNotNull(repositories.tracks.getById(TRACK).getOrThrow())
            assertEquals(listOf(point(0), point(1)), read.points, "the point with milliseconds is left out on the read")
            assertEquals(1, read.excludedPointCount)
            assertEquals(ORIGIN.id, read.originWaypointId)
            assertEquals(listOf(ORIGIN), repositories.waypoints.getForTrack(TRACK).getOrThrow())
            assertEquals(emptyList(), gate("holder after a write", path, repositories.protectionSetOn), "the gate refused the holder's files")
        } finally {
            repositories.close()
        }

        val afterClose = databaseFiles(path).filter { NSFileManager.defaultManager.fileExistsAtPath(it) }
        println("FILES ${platform()} holder after close: present ${afterClose.map { it.substringAfterLast('/') }}")
        repositories = ForagerRepositories.open(path)
        try {
            repositories.tracks.end(TRACK, T0 + 9_000L).getOrThrow()
            assertEquals(T0 + 9_000L, repositories.tracks.getById(TRACK).getOrThrow()?.endedAtEpochMillis)
            assertEquals(emptyList(), gate("holder after reopening and a write", path, repositories.protectionSetOn), "the gate refused the reopened files")
        } finally {
            repositories.close()
        }
    }

    @Test
    fun theAppsDatabaseIsForagerDbInLibraryApplicationSupport() = runTest {
        val path = ForagerRepositories.defaultDatabasePath()
        println("FILES ${platform()} default path: $path")
        assertTrue(path.endsWith("/Library/Application Support/forager.db"), path)
        databaseFiles(path).forEach { NSFileManager.defaultManager.removeItemAtPath(it, null) }
        val repositories = ForagerRepositories.open()
        try {
            repositories.waypoints.save(ORIGIN.copy(trackId = null, designation = null)).getOrThrow()
            assertEquals(emptyList(), gate("default path after a write", path, repositories.protectionSetOn), "the gate refused the app's own files")
            val folder = path.substringBeforeLast('/')
            println("FILES ${platform()} default path folder: protection-set=${folder in repositories.protectionSetOn} ${recordedUrlProtection(folder)}")
            assertTrue(folder in repositories.protectionSetOn, "the class-C call on the folder $folder succeeded")
        } finally {
            repositories.close()
            databaseFiles(path).forEach { NSFileManager.defaultManager.removeItemAtPath(it, null) }
        }
    }

    /**
     * Control: the exclusion set, the protection call skipped. The gate must refuse every file by its "set succeeded" check,
     * and only by it (the exclusion check passes).
     */
    @Test
    fun controlTheGateRefusesFilesWhoseProtectionWasNotSet() = runTest {
        val protectionSetOn = mutableSetOf<String>()
        val path = writtenWithout(freshFolder("no-protection") + "/forager.db") { excludeFromBackup(it) }
        val problems = gate("control, protection call skipped", path, protectionSetOn)
        assertEquals(databaseFiles(path).map { "$it: no successful class-C call recorded" }, problems)
    }

    /**
     * Control: the protection call made and recorded, the exclusion skipped. The gate must refuse every file by its
     * exclusion read-back, and only by it.
     */
    @Test
    fun controlTheGateRefusesFilesNotExcludedFromBackup() = runTest {
        val protectionSetOn = mutableSetOf<String>()
        val path = writtenWithout(freshFolder("no-exclusion") + "/forager.db") {
            setProtectionClassC(it)
            protectionSetOn += it
        }
        val problems = gate("control, no backup exclusion set", path, protectionSetOn)
        assertEquals(databaseFiles(path).map { "$it: excluded from backup is false, not true" }, problems)
    }

    /**
     * Recorded, not gating (after app run 47288491664, where every file read NSURLFileProtectionCompleteUntilFirstUserAuthentication
     * as a URL resource value, the control's unset files too, and NSFileManager reported no protection key at all): does
     * the simulator report a class other than C when one is set? Three scratch files: class A (Complete) and None set by
     * NSFileManager, class A set as a URL resource value. Prints what each reads back; asserts nothing.
     */
    @Test
    fun recordedTheSimulatorsReadingOfOtherProtectionClasses() {
        val folder = freshFolder("probe")
        val fm = NSFileManager.defaultManager
        val cases = listOf(
            "complete-by-attributes" to { p: String -> fm.setAttributes(mapOf<Any?, Any?>(NSFileProtectionKey to NSFileProtectionComplete), p, null) },
            "none-by-attributes" to { p: String -> fm.setAttributes(mapOf<Any?, Any?>(NSFileProtectionKey to NSFileProtectionNone), p, null) },
            "complete-by-url" to { p: String -> NSURL.fileURLWithPath(p).setResourceValue(NSURLFileProtectionComplete, NSURLFileProtectionKey, null) },
        )
        for ((name, set) in cases) {
            val path = "$folder/$name"
            check(fm.createFileAtPath(path, contents = null, attributes = null)) { "could not create $path" }
            val ok = set(path)
            println("FILES ${platform()} probe $name: set returned $ok; protection=${protectionOf(path)} ${recordedUrlProtection(path)}")
        }
    }

    /**
     * A database opened without the holder (the app's builder only), a write made, then only [apply] run on each file,
     * while it is still open so its -wal and -shm exist; the gate is read before the close.
     */
    private suspend fun writtenWithout(path: String, apply: (String) -> Unit): String {
        val database = foragerDatabaseBuilder(path).build()
        RoomWaypointRepository(database.waypointDao()).save(ORIGIN).getOrThrow()
        database.useWriterConnection { it.usePrepared("PRAGMA journal_mode") { s -> s.step() } }
        databaseFiles(path).forEach {
            assertTrue(NSFileManager.defaultManager.fileExistsAtPath(it), "$it exists while the database is open")
            apply(it)
        }
        openDatabases += database
        return path
    }

    private val openDatabases = mutableListOf<ForagerDatabase>()

    @AfterTest
    fun closeControls() {
        openDatabases.forEach { it.close() }
    }

    /**
     * The gate: every database file present, its class-C call recorded as succeeded in [protectionSetOn], and excluded from
     * backup as read back from the file. Returns the problems, empty when it passes. The protection class as Foundation
     * reports it is printed only (report section 8.3).
     */
    private fun gate(what: String, path: String, protectionSetOn: Set<String>): List<String> {
        val problems = mutableListOf<String>()
        for (file in databaseFiles(path)) {
            val present = NSFileManager.defaultManager.fileExistsAtPath(file)
            val protectionSet = file in protectionSetOn
            val excluded = excludedOf(file)
            println(
                "FILES ${platform()} $what: ${file.substringAfterLast('/')} present=$present protection-set=$protectionSet " +
                    "excluded=$excluded ${recordedUrlProtection(file)}",
            )
            if (!present) {
                problems += "$file: absent"
                continue
            }
            if (!protectionSet) problems += "$file: no successful class-C call recorded"
            if (excluded != true) problems += "$file: excluded from backup is $excluded, not true"
        }
        return problems
    }

    /** Printed, never gated: the planner's label for it (option (b)), so no line reads it as evidence. */
    private fun recordedUrlProtection(path: String): String =
        "url-protection=${urlProtectionOf(path)} (constant on the simulator; not evidence)"

    private fun protectionOf(path: String): String? =
        NSFileManager.defaultManager.attributesOfItemAtPath(path, null)?.get(NSFileProtectionKey) as String?

    /** Printed only: the same class read the other way Foundation offers, as a URL resource value. */
    private fun urlProtectionOf(path: String): Any? =
        NSURL.fileURLWithPath(path).resourceValuesForKeys(listOf(NSURLFileProtectionKey), null)?.get(NSURLFileProtectionKey)

    /** Read from a new NSURL each time, so no cached resource value is read. */
    private fun excludedOf(path: String): Boolean? =
        (NSURL.fileURLWithPath(path).resourceValuesForKeys(listOf(NSURLIsExcludedFromBackupKey), null)
            ?.get(NSURLIsExcludedFromBackupKey) as NSNumber?)?.boolValue

    private fun freshFolder(name: String): String {
        val folder = NSTemporaryDirectory().trimEnd('/') + "/forager-repositories-test/" + name
        val fm = NSFileManager.defaultManager
        fm.removeItemAtPath(folder, null)
        check(fm.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)) { "could not create $folder" }
        return folder
    }

    private fun platform(): String =
        if (NSProcessInfo.processInfo.environment["SIMULATOR_UDID"] != null) "iosSimulatorArm64" else "ios (no SIMULATOR_UDID)"

    private companion object {
        const val TRACK = "holder-walk"
        const val T0 = 1_796_256_000_000L
        fun point(second: Int) = TrackPoint(
            lat = second / 10_000.0, lng = second / 5_000.0, altitude = 100.5, accuracyMeters = 4.5f,
            timestampEpochMillis = T0 + second * 1_000L,
        )
        val ORIGIN = Waypoint(
            id = "holder-origin", lat = 0.0, lng = 0.0, altitude = null, name = "Start", note = "",
            createdAtEpochMillis = T0, trackId = TRACK, designation = WaypointDesignation.ORIGIN,
        )
    }
}
