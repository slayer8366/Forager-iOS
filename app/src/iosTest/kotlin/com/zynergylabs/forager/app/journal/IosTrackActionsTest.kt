@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.GpxEncoder
import com.zynergylabs.forager.app.domain.NETWORK_FIX_EXCLUSION_RULES
import com.zynergylabs.forager.app.domain.model.GpxDocument
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.test.runTest
import platform.posix.memcpy
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSFileModificationDate
import platform.Foundation.dateWithTimeIntervalSinceNow
import platform.Foundation.NSFileManager
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Journal's delete and GPX file through Forager's shared code (RECORD -348; Forager -2317), on the simulator over a
 * real database in a temporary folder: the file is exactly `GpxEncoder`'s text for the track as shown, its waypoints with
 * no heights and its full record with the raw ones, under Android's name for the start in the phone's zone; a full record
 * that cannot be read makes a partial file; delete detaches the track's waypoints and removes it. Synthetic coordinates.
 */
class IosTrackActionsTest {
    private val start = 1_798_761_600_000L // 2027-01-01T00:00:00Z

    private fun folder(name: String): String {
        val path = NSTemporaryDirectory().trimEnd('/') + "/journal-actions-test/" + name
        NSFileManager.defaultManager.removeItemAtPath(path, null)
        return path
    }

    private suspend fun seeded(name: String): Pair<ForagerDatabaseHolder, ForagerRepositories> {
        val path = folder(name) + "/forager.db"
        val holder = ForagerDatabaseHolder(open = { ForagerRepositories.open(path) }, processStartedAtEpochMillis = start, watchedTrackId = { null })
        val repositories = holder.repositories()
        repositories.tracks.create(Track("t1", "Walk & <test>", start, null, emptyList())).getOrThrow()
        repositories.tracks.appendPoints(
            "t1",
            listOf(
                TrackPoint(0.001, 0.002, 120.5, 4.5f, start, 1.25f, 0.5f),
                TrackPoint(0.0011, 0.0021, 121.0, 30f, start + 1_437L),
                TrackPoint(0.0012, 0.0022, null, 3.9f, start + 4_000L),
            ),
        ).getOrThrow()
        repositories.tracks.end("t1", start + 4_000L).getOrThrow()
        repositories.waypoints.save(Waypoint(id = "w1", lat = 0.0012, lng = 0.0022, altitude = 121.5, name = "Mark", note = "", createdAtEpochMillis = start + 3_000L, trackId = "t1")).getOrThrow()
        repositories.waypoints.save(Waypoint(id = "w2", lat = 0.003, lng = 0.003, altitude = null, name = "Other", note = "", createdAtEpochMillis = start)).getOrThrow()
        return holder to repositories
    }

    @Test
    fun theFileIsTheSharedWritersTextWithNoHeightsUnderAndroidsName() = runTest {
        val (holder, repositories) = seeded("file")
        try {
            val out = folder("file-out")
            val writer = IosGpxFileWriter(holder, folder = { out }, zone = { checkNotNull(NSTimeZone.timeZoneWithName("America/Los_Angeles")) })
            val shown = checkNotNull(repositories.tracks.getById("t1").getOrThrow())
            val file = writer.write(shown) as GpxFile.Written
            assertEquals("forager-track-2026-12-31-160000.gpx", file.path.substringAfterLast('/'), "Android's name for the start in the phone's zone")
            assertEquals(out, file.path.substringBeforeLast('/').substringBeforeLast('/'), "not in a folder of its own under the shared folder")
            assertFalse(file.fullRecordMissing)
            val expected = GpxEncoder.encode(
                GpxDocument(
                    track = shown.copy(points = shown.points.map { it.copy(altitude = null) }),
                    waypoints = repositories.waypoints.getForTrack("t1").getOrThrow().map { it.copy(altitude = null) },
                    fullRecord = repositories.tracks.getFullRecord("t1").getOrThrow(),
                    exclusionRules = NETWORK_FIX_EXCLUSION_RULES,
                ),
            )
            val written = readText(file.path)
            assertEquals(expected, written)
            assertFalse("<ele>" in written, "a <trkpt> or <wpt> carries a height (RECORD -348: no heights for now)")
            assertTrue("ele=\"120.5\"" in written, "the full record keeps the raw height")
            assertTrue("Other" !in written, "a waypoint not dropped on the track is in its file")
            assertTrue("kept=\"false\" excludedByRule=\"timestampMillisNonZero\"" in written, "the set-aside point and its rule")
        } finally {
            repositories.close()
        }
    }

    @Test
    fun aFullRecordThatCannotBeReadMakesAPartialFile() = runTest {
        val (holder, repositories) = seeded("partial")
        try {
            val writer = IosGpxFileWriter(holder, folder = { folder("partial-out") }, fullRecord = { Result.failure(IllegalStateException("test")) })
            val file = writer.write(checkNotNull(repositories.tracks.getById("t1").getOrThrow())) as GpxFile.Written
            assertTrue(file.fullRecordMissing)
            assertFalse("forager:fullRecord" in readText(file.path))
        } finally {
            repositories.close()
        }
    }

    // The review's S10: the shared file and its folder take the database folder's protection class (C), set explicitly.
    @Test
    fun theFileAndItsFolderTakeTheDatabasesProtectionClass() = runTest {
        val (holder, repositories) = seeded("protect")
        try {
            val out = folder("protect-out")
            val writer = IosGpxFileWriter(holder, folder = { out })
            val file = writer.write(checkNotNull(repositories.tracks.getById("t1").getOrThrow())) as GpxFile.Written
            assertEquals(setOf(out, file.path.substringBeforeLast('/'), file.path), writer.protectionSetOn, "class C set on the folders and the file")
        } finally {
            repositories.close()
        }
    }

    @Test
    fun aFileWhoseProtectionCannotBeSetIsNotWrittenAndNotLeft() = runTest {
        val (holder, repositories) = seeded("protect-fails")
        try {
            val out = folder("protect-fails-out")
            val writer = IosGpxFileWriter(holder, folder = { out }, protect = { path, _ -> if (path.endsWith(".gpx")) error("test: no protection") })
            val file = writer.write(checkNotNull(repositories.tracks.getById("t1").getOrThrow()))
            assertTrue(file is GpxFile.NotWritten, "a file without its protection class was offered for sharing")
            assertTrue(NSFileManager.defaultManager.contentsOfDirectoryAtPath(out, null).orEmpty().isEmpty(), "the unprotected file was left")
        } finally {
            repositories.close()
        }
    }

    // The owner, 2026-12-14 ("Keep it, as Android"): a file the guard's check answered FAILED for is kept, so a second Share
    // of the same track must not overwrite it. Each share is written in a folder of its own, under Android's name
    // (gpxExportFileName, as Android's TrackGpxExporter.fileNameFor), so the file the recipient sees keeps that name.
    @Test
    fun twoSharesOfOneTrackHaveFilesOfTheirOwnUnderAndroidsName() = runTest {
        val (holder, repositories) = seeded("two")
        try {
            val out = folder("two-out")
            val writer = IosGpxFileWriter(holder, folder = { out }, zone = { checkNotNull(NSTimeZone.timeZoneWithName("America/Los_Angeles")) })
            val track = checkNotNull(repositories.tracks.getById("t1").getOrThrow())
            val first = writer.write(track) as GpxFile.Written
            val second = writer.write(track) as GpxFile.Written
            assertTrue(first.path != second.path, "both shares were written to one path: ${first.path}")
            assertEquals("forager-track-2026-12-31-160000.gpx", first.path.substringAfterLast('/'))
            assertEquals("forager-track-2026-12-31-160000.gpx", second.path.substringAfterLast('/'))
            assertTrue(NSFileManager.defaultManager.fileExistsAtPath(first.path), "the second share removed or moved the first's file")
        } finally {
            repositories.close()
        }
    }

    // As Android's deleteStaleExports before each export (TrackGpxExporter.kt:73-93): what was shared more than an hour ago
    // goes at the next write; anything newer stays (a kept file a late sheet may still use).
    @Test
    fun aShareOlderThanAnHourGoesAtTheNextWriteAndANewerOneStays() = runTest {
        val (holder, repositories) = seeded("stale")
        try {
            val out = folder("stale-out")
            assertEquals(null, writeUtf8("$out/old/old.gpx", "<gpx/>"))
            assertEquals(null, writeUtf8("$out/new/new.gpx", "<gpx/>"))
            assertTrue(
                NSFileManager.defaultManager.setAttributes(
                    mapOf<Any?, Any?>(NSFileModificationDate to NSDate.dateWithTimeIntervalSinceNow(-7_200.0)),
                    ofItemAtPath = "$out/old",
                    error = null,
                ),
                "the test could not age the old share",
            )
            IosGpxFileWriter(holder, folder = { out }).write(checkNotNull(repositories.tracks.getById("t1").getOrThrow()))
            assertFalse(NSFileManager.defaultManager.fileExistsAtPath("$out/old"), "a share two hours old was not swept")
            assertTrue(NSFileManager.defaultManager.fileExistsAtPath("$out/new/new.gpx"), "a share newer than an hour was swept")
        } finally {
            repositories.close()
        }
    }

    // Rename through Forager's shared RenameTrackUseCase (c38f2f5e2): the typed text trimmed, a blank one saved as no name.
    @Test
    fun renameWritesTheTrimmedNameAndABlankOneClearsIt() = runTest {
        val (holder, repositories) = seeded("rename")
        try {
            val rename = sharedTrackRename(holder)
            rename.rename("t1", "  Ridge loop ").getOrThrow()
            assertEquals("Ridge loop", repositories.tracks.getById("t1").getOrThrow()?.name)
            rename.rename("t1", "   ").getOrThrow()
            assertNull(repositories.tracks.getById("t1").getOrThrow()?.name)
        } finally {
            repositories.close()
        }
    }

    // The follow-up's S2. Forager's rename at c38f2f5e2 writes one column (`TrackDao.updateName`, an UPDATE with no row
    // count, TrackDao.kt:90-91; RoomTrackRepository.rename, RoomTrackRepository.kt:90-91), so a rename of a deleted track
    // succeeds writing nothing; the iPhone's rename reads the track back and reports it gone.
    @Test
    fun aRenameOfADeletedTrackIsReportedGone() = runTest {
        val (holder, repositories) = seeded("rename-gone")
        try {
            repositories.tracks.delete("t1").getOrThrow()
            val result = sharedTrackRename(holder).rename("t1", "Ridge")
            assertTrue(result.exceptionOrNull() is TrackGone, "a rename of a deleted track was reported as written: $result")
        } finally {
            repositories.close()
        }
    }

    // The recorder's writes are column UPDATEs and point inserts (TrackDao.kt:73-87, :59-60; its one whole-row write,
    // insertTrack at :55-56, is the start's), so a name given during a recording survives them.
    @Test
    fun aNameGivenDuringARecordingSurvivesTheRecordersWrites() = runTest {
        val (holder, repositories) = seeded("rename-recording")
        try {
            val tracks = repositories.tracks
            tracks.create(Track("rec", null, start + 60_000L, null, emptyList())).getOrThrow()
            sharedTrackRename(holder).rename("rec", "Morning loop").getOrThrow()
            tracks.appendPoints("rec", listOf(TrackPoint(0.002, 0.002, 100.0, 5f, start + 61_000L))).getOrThrow()
            tracks.setOriginWaypoint("rec", "w2").getOrThrow()
            assertEquals(true, tracks.endIfOpen("rec", start + 62_000L).getOrThrow())
            assertEquals("Morning loop", tracks.getById("rec").getOrThrow()?.name)
        } finally {
            repositories.close()
        }
    }

    @Test
    fun deleteDetachesTheTracksWaypointsAndRemovesIt() = runTest {
        val (holder, repositories) = seeded("delete")
        try {
            sharedTrackDelete(holder).delete("t1").getOrThrow()
            assertNull(repositories.tracks.getById("t1").getOrThrow())
            val all = repositories.waypoints.getAll().getOrThrow().associateBy { it.id }
            assertEquals(setOf("w1", "w2"), all.keys, "the waypoints stay")
            assertNull(all.getValue("w1").trackId, "the dropped waypoint is detached")
        } finally {
            repositories.close()
        }
    }

    private fun readText(path: String): String {
        val data = checkNotNull(NSData.dataWithContentsOfFile(path)) { "no file at $path" }
        val bytes = ByteArray(data.length.toInt())
        if (bytes.isNotEmpty()) bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
        return bytes.decodeToString(throwOnInvalidSequence = true)
    }
}
