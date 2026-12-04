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
import platform.Foundation.NSFileProtectionCompleteUntilFirstUserAuthentication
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
 * shared repositories, then the gate, which reads both attributes back from the database file and its `-wal` and `-shm`:
 * protection class C, and excluded from backup (the owner's privacy feature, RECORD -289). Two controls, each with one of
 * the two left off, must be refused by the same gate. Every reading is printed on a `FILES` line.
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
            assertEquals(emptyList(), gate("holder after a write", path), "the gate refused the holder's files")
        } finally {
            repositories.close()
        }

        val afterClose = databaseFiles(path).filter { NSFileManager.defaultManager.fileExistsAtPath(it) }
        println("FILES ${platform()} holder after close: present ${afterClose.map { it.substringAfterLast('/') }}")
        repositories = ForagerRepositories.open(path)
        try {
            repositories.tracks.end(TRACK, T0 + 9_000L).getOrThrow()
            assertEquals(T0 + 9_000L, repositories.tracks.getById(TRACK).getOrThrow()?.endedAtEpochMillis)
            assertEquals(emptyList(), gate("holder after reopening and a write", path), "the gate refused the reopened files")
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
            assertEquals(emptyList(), gate("default path after a write", path), "the gate refused the app's own files")
            val folder = path.substringBeforeLast('/')
            val folderClass = protectionOf(folder)
            println("FILES ${platform()} default path folder: protection=$folderClass")
            assertEquals(NSFileProtectionCompleteUntilFirstUserAuthentication, folderClass, "the folder's protection class")
        } finally {
            repositories.close()
            databaseFiles(path).forEach { NSFileManager.defaultManager.removeItemAtPath(it, null) }
        }
    }

    /** Control: the exclusion set, the protection class not. The gate must refuse every file for its protection only. */
    @Test
    fun controlTheGateRefusesFilesWithoutTheProtectionClass() = runTest {
        val path = writtenWithout(freshFolder("no-protection") + "/forager.db") { excludeFromBackup(it) }
        val problems = gate("control, no protection class set", path)
        assertEquals(databaseFiles(path).map { "$it: protection is ${protectionOf(it)}, not class C" }, problems)
    }

    /** Control: the protection class set, the exclusion not. The gate must refuse every file for its exclusion only. */
    @Test
    fun controlTheGateRefusesFilesNotExcludedFromBackup() = runTest {
        val path = writtenWithout(freshFolder("no-exclusion") + "/forager.db") { setProtectionClassC(it) }
        val problems = gate("control, no backup exclusion set", path)
        assertEquals(databaseFiles(path).map { "$it: excluded from backup is ${excludedOf(it)}, not true" }, problems)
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
            println("FILES ${platform()} probe $name: set returned $ok; protection=${protectionOf(path)} url-protection=${urlProtectionOf(path)}")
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

    /** The gate: every database file present, class C, excluded from backup. Returns the problems, empty when it passes. */
    private fun gate(what: String, path: String): List<String> {
        val problems = mutableListOf<String>()
        for (file in databaseFiles(path)) {
            val present = NSFileManager.defaultManager.fileExistsAtPath(file)
            val protection = protectionOf(file)
            val excluded = excludedOf(file)
            println(
                "FILES ${platform()} $what: ${file.substringAfterLast('/')} present=$present protection=$protection excluded=$excluded " +
                    "url-protection=${urlProtectionOf(file)} attribute-keys=${attributeKeysOf(file)}",
            )
            if (!present) {
                problems += "$file: absent"
                continue
            }
            if (protection != NSFileProtectionCompleteUntilFirstUserAuthentication) problems += "$file: protection is $protection, not class C"
            if (excluded != true) problems += "$file: excluded from backup is $excluded, not true"
        }
        return problems
    }

    private fun protectionOf(path: String): String? =
        NSFileManager.defaultManager.attributesOfItemAtPath(path, null)?.get(NSFileProtectionKey) as String?

    /** Printed only: the same class read the other way Foundation offers, as a URL resource value. */
    private fun urlProtectionOf(path: String): Any? =
        NSURL.fileURLWithPath(path).resourceValuesForKeys(listOf(NSURLFileProtectionKey), null)?.get(NSURLFileProtectionKey)

    /** Printed only: every attribute key Foundation reports for the file, sorted. */
    private fun attributeKeysOf(path: String): List<String> =
        NSFileManager.defaultManager.attributesOfItemAtPath(path, null)?.keys?.map { it.toString() }?.sorted() ?: emptyList()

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
