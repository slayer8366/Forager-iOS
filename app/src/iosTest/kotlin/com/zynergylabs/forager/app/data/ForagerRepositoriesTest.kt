package com.zynergylabs.forager.app.data

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.domain.model.WaypointDesignation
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
 * The holder on the iOS simulator (dispatch 2026-12-04-repositories-ios-build; RECORD -288, -289, -291, -295). The owner,
 * RECORD -295: "Excluded subfolder (Recommended)": the database in its own folder, the folder itself excluded from backup,
 * so every file SQLite or Room creates in it is excluded from the moment it exists.
 *
 * The gate lists the folder and requires:
 * - the folder excluded from backup (read back) and its class-C call recorded;
 * - `forager.db` present;
 * - every file in the folder excluded, by its own key or by the folder's (both printed), and its class-C call recorded on
 *   it or on the folder. Each file is printed by name, so a `.lck` or `-journal` shows.
 * The protection class itself cannot be read back on the simulator (report section 8.3); the record is written only by the
 * real setter after Foundation's call succeeded, and the URL value is printed as "constant on the simulator; not evidence".
 * Every control runs the holder itself with one call replaced by one that does nothing (the review's S2).
 */
@OptIn(ExperimentalForeignApi::class)
class ForagerRepositoriesTest {

    @Test
    fun theHoldersFolderAndEveryFileInItAreExcludedAfterAWriteAfterClosingAndAfterReopening() = runTest {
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
            assertEquals(emptyList(), gate("holder after a write", path, repositories.protectionSetOn), "the gate refused the holder's folder")
        } finally {
            repositories.close()
        }
        assertEquals(emptyList(), gate("holder after closing", path, repositories.protectionSetOn), "the gate refused the closed folder")

        repositories = ForagerRepositories.open(path)
        try {
            repositories.tracks.end(TRACK, T0 + 9_000L).getOrThrow()
            assertEquals(T0 + 9_000L, repositories.tracks.getById(TRACK).getOrThrow()?.endedAtEpochMillis)
            assertEquals(emptyList(), gate("holder after reopening and a write", path, repositories.protectionSetOn), "the gate refused the reopened folder")
        } finally {
            repositories.close()
        }
    }

    @Test
    fun theAppsDatabaseIsForagerDbInApplicationSupportDatabase() = runTest {
        val path = ForagerRepositories.defaultDatabasePath()
        val folder = path.substringBeforeLast('/')
        println("FILES ${platform()} default path: $path")
        assertTrue(path.endsWith("/Library/Application Support/Database/forager.db"), path)
        NSFileManager.defaultManager.removeItemAtPath(folder, null)
        val repositories = ForagerRepositories.open()
        try {
            repositories.waypoints.save(ORIGIN.copy(trackId = null, designation = null)).getOrThrow()
            assertEquals(emptyList(), gate("default path after a write", path, repositories.protectionSetOn), "the gate refused the app's own folder")
        } finally {
            repositories.close()
            NSFileManager.defaultManager.removeItemAtPath(folder, null)
        }
    }

    /** A file put in the folder by another route than SQLite or the holder reads excluded through the folder. */
    @Test
    fun aStrayFileInTheFolderIsExcludedThroughTheFolder() = runTest {
        val path = freshFolder("stray") + "/forager.db"
        val repositories = ForagerRepositories.open(path)
        try {
            val stray = plantStray(path)
            assertEquals(emptyList(), gate("stray file planted", path, repositories.protectionSetOn), "the gate refused a stray file")
            assertEquals(false, excludedOf(stray), "the stray file has no key of its own; the folder's covers it")
        } finally {
            repositories.close()
        }
    }

    /** The holder with its per-file exclusion replaced by nothing: every file is still covered by the folder's key. */
    @Test
    fun theFolderCoversTheFilesWhenThePerFileExclusionIsPatchedOut() = runTest {
        val path = freshFolder("no-file-exclusion") + "/forager.db"
        val repositories = ForagerRepositories.open(path, DatabaseFileCalls(excludeFile = {}))
        try {
            repositories.waypoints.save(ORIGIN).getOrThrow()
            assertEquals(emptyList(), gate("per-file exclusion patched out", path, repositories.protectionSetOn))
            entries(path).forEach { assertEquals(false, excludedOf(it), "$it has no key of its own") }
        } finally {
            repositories.close()
        }
    }

    /** Control: the holder with its class-C call replaced by nothing. Refused by the record check alone, on the folder and every file. */
    @Test
    fun controlTheHolderWithTheProtectionCallPatchedOutIsRefused() = runTest {
        val path = freshFolder("no-protection") + "/forager.db"
        val repositories = ForagerRepositories.open(path, DatabaseFileCalls(protect = { _, _ -> }))
        try {
            repositories.waypoints.save(ORIGIN).getOrThrow()
            val problems = gate("control, protection call patched out", path, repositories.protectionSetOn)
            val folder = path.substringBeforeLast('/')
            assertEquals(
                listOf("$folder: folder has no successful class-C call recorded") +
                    entries(path).map { "$it: no successful class-C call recorded on it or its folder" },
                problems,
            )
        } finally {
            repositories.close()
        }
    }

    /**
     * Control: the holder with the folder's exclusion replaced by nothing, and a stray file planted. Refused on the folder
     * and on the stray file (the holder still excludes the files it knows), by the exclusion checks alone.
     */
    @Test
    fun controlTheHolderWithTheFolderExclusionSkippedIsRefused() = runTest {
        val path = freshFolder("no-folder-exclusion") + "/forager.db"
        val repositories = ForagerRepositories.open(path, DatabaseFileCalls(excludeFolder = {}))
        try {
            val stray = plantStray(path)
            val problems = gate("control, folder exclusion skipped, stray planted", path, repositories.protectionSetOn)
            val folder = path.substringBeforeLast('/')
            assertEquals(
                listOf(
                    "$folder: folder excluded from backup is false, not true",
                    "$stray: not excluded from backup (own false, folder false)",
                ),
                problems,
            )
        } finally {
            repositories.close()
        }
    }

    /**
     * Control (the re-review's SF1): the holder with its folder listing replaced by one that fails, as Foundation's does
     * when it returns no listing. Opening must fail, not carry on with an empty list of files.
     */
    @Test
    fun controlTheHolderFailsToOpenWhenTheFolderCannotBeListed() = runTest {
        val path = freshFolder("no-listing") + "/forager.db"
        val failure = runCatching { ForagerRepositories.open(path, DatabaseFileCalls(listFolder = { null })) }
        failure.getOrNull()?.close()
        val message = failure.exceptionOrNull()?.message
        println("FILES ${platform()} control, folder listing fails: open ${if (failure.isSuccess) "succeeded" else "failed: $message"}")
        assertTrue(failure.isFailure, "the holder opened although the folder could not be listed")
        assertEquals("could not list the database folder ${path.substringBeforeLast('/')}", message)
    }

    /** Control: the holder with both exclusions replaced by nothing. Refused on the folder and on every file in it. */
    @Test
    fun controlTheHolderWithBothExclusionsSkippedIsRefused() = runTest {
        val path = freshFolder("no-exclusion") + "/forager.db"
        val repositories = ForagerRepositories.open(path, DatabaseFileCalls(excludeFolder = {}, excludeFile = {}))
        try {
            repositories.waypoints.save(ORIGIN).getOrThrow()
            val problems = gate("control, both exclusions skipped", path, repositories.protectionSetOn)
            val folder = path.substringBeforeLast('/')
            assertEquals(
                listOf("$folder: folder excluded from backup is false, not true") +
                    entries(path).map { "$it: not excluded from backup (own false, folder false)" },
                problems,
            )
        } finally {
            repositories.close()
        }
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

    /** A file created in the database's folder with NSFileManager, as any other code could. */
    private fun plantStray(databasePath: String): String {
        val stray = databasePath.substringBeforeLast('/') + "/forager.db.stray"
        check(NSFileManager.defaultManager.createFileAtPath(stray, contents = null, attributes = null)) { "could not create $stray" }
        return stray
    }

    /** Every entry in the database's folder, full paths, sorted. */
    private fun entries(databasePath: String): List<String> {
        val folder = databasePath.substringBeforeLast('/')
        val names = NSFileManager.defaultManager.contentsOfDirectoryAtPath(folder, null)?.map { it.toString() } ?: emptyList()
        return names.sorted().map { "$folder/$it" }
    }

    /**
     * The gate (RECORD -295). Returns the problems, empty when it passes; prints the folder and every file in it by name.
     */
    private fun gate(what: String, databasePath: String, protectionSetOn: Set<String>): List<String> {
        val problems = mutableListOf<String>()
        val folder = databasePath.substringBeforeLast('/')
        val folderExcluded = excludedOf(folder)
        val folderProtected = folder in protectionSetOn
        val files = entries(databasePath)
        println(
            "FILES ${platform()} $what: folder ${folder.substringAfterLast('/')} excluded=$folderExcluded " +
                "protection-set=$folderProtected ${recordedUrlProtection(folder)}; holds ${files.map { it.substringAfterLast('/') }}",
        )
        if (folderExcluded != true) problems += "$folder: folder excluded from backup is $folderExcluded, not true"
        if (!folderProtected) problems += "$folder: folder has no successful class-C call recorded"
        if (databasePath !in files) problems += "$databasePath: absent"
        for (file in files) {
            val own = excludedOf(file)
            val protectionSet = file in protectionSetOn
            println(
                "FILES ${platform()} $what: ${file.substringAfterLast('/')} excluded own=$own via-folder=${folderExcluded == true} " +
                    "protection-set own=$protectionSet via-folder=$folderProtected ${recordedUrlProtection(file)}",
            )
            if (own != true && folderExcluded != true) problems += "$file: not excluded from backup (own $own, folder $folderExcluded)"
            if (!protectionSet && !folderProtected) problems += "$file: no successful class-C call recorded on it or its folder"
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
