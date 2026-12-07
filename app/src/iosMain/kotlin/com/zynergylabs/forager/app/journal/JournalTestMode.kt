@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.journal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room3.useWriterConnection
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.frame.MapScreenState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.create
import platform.Foundation.writeToFile

/**
 * The Journal under the UI tests (launch argument [JOURNAL_TEST_ARGUMENT]), test words and synthetic coordinates only:
 * - a database of its own in the temporary folder, emptied at launch unless `journal-keep-db` is given (so a test can
 *   relaunch and see what was written), seeded with [seedTracks];
 * - the process's abandoned-track sweep over it (the seeded track left open before this launch is ended by it);
 * - stand-ins for the three actions that wait on Forager's pins (RECORD -348): delete through the shared repository's
 *   `delete` alone (the real delete-track rule moves into `:shared` in Forager -2314), rename through one SQL update (the
 *   repository's `rename` is on Forager's unmerged rows/rename branch), and a GPX file of test text (the real writer moves
 *   into `:shared` in Forager -2314). `journal-partial` makes the file "partial"; `journal-unwritable` makes it fail.
 * None of these is reachable without the argument.
 */
internal fun journalTestState(arguments: List<String>, frame: MapScreenState, texts: JournalTexts, scope: CoroutineScope): JournalState {
    val folder = NSTemporaryDirectory().trimEnd('/') + "/journal-ui-test"
    val path = "$folder/forager.db"
    if ("journal-keep-db" !in arguments) NSFileManager.defaultManager.removeItemAtPath(folder, null)
    val holder = ForagerDatabaseHolder.of(frame.processStartEpochMillis, path)
    val seeded = Mutex()
    var seedDone = "journal-keep-db" in arguments
    val source = JournalTrackSource {
        seeded.withLock {
            if (!seedDone) {
                seedTracks(holder, frame.processStartEpochMillis)
                seedDone = true
            }
        }
        holderTrackSource(holder).tracks()
    }
    val actions = JournalActions(
        delete = TrackDelete { id -> holder.repositories().tracks.delete(id) },
        rename = TrackRename { id, name ->
            runCatching<Unit> {
                holder.repositories().database.useWriterConnection { connection ->
                    connection.usePrepared("UPDATE tracks SET name = ? WHERE id = ?") { statement ->
                        if (name == null) statement.bindNull(1) else statement.bindText(1, name)
                        statement.bindText(2, id)
                        statement.step()
                    }
                }
            }
        },
        gpx = GpxFileWriter { track -> testGpxFile(track, arguments) },
    )
    return JournalState(
        source = source,
        actions = actions,
        messages = frame.messages,
        share = RecordingShare(frame.share),
        remover = IosSharedFiles,
        prompt = IosRenamePrompt(),
        texts = texts,
        scope = scope,
    )
}

private var lastShare: String by mutableStateOf("none")
private var lastSharePath: String = ""

/** The Journal's probe line in test mode: the last share's result and whether its file is still on disk. */
internal fun journalTestProbe(): String =
    "shareResult=$lastShare;shareFileLeft=${if (lastSharePath.isNotEmpty() && NSFileManager.defaultManager.fileExistsAtPath(lastSharePath)) 1 else 0}"

/** The frame's share seam, with what it reported kept for the probe. */
private class RecordingShare(private val inner: FrameShare) : FrameShare {
    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
        lastSharePath = path
        inner.shareFile(path) { result ->
            onFinished(result)
            lastShare = result.name
        }
    }
}

private fun testGpxFile(track: Track, arguments: List<String>): GpxFile {
    if ("journal-unwritable" in arguments) return GpxFile.NotWritten(IllegalStateException("UI test: an unwritable file"))
    val folder = sharedTracksFolder()
    NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = null)
    val path = "$folder/journal-ui-test-${track.id}.gpx"
    @Suppress("CAST_NEVER_SUCCEEDS")
    val written = (NSString.create(string = "<gpx version=\"1.1\" creator=\"UI test\"/>\n") as NSString)
        .writeToFile(path, atomically = true, encoding = NSUTF8StringEncoding, error = null)
    return if (written) GpxFile.Written(path, fullRecordMissing = "journal-partial" in arguments) else GpxFile.NotWritten(IllegalStateException("not written"))
}

/** Test track ids, for the UI tests. */
internal const val TEST_LONG_WALK = "ui-long-walk"
internal const val TEST_SHORT_WALK = "ui-short-walk"
internal const val TEST_RECORDING = "ui-recording"
internal const val TEST_LEFT_OPEN = "ui-left-open"
internal const val TEST_COARSE = "ui-coarse"

/**
 * Five synthetic tracks near 0,0, all whole-second times but where said:
 * - [TEST_LONG_WALK]: finished, 31 points north along the meridian, about 5.6 km, 2 h 10 min, no heights;
 * - [TEST_SHORT_WALK]: finished, 21 points, about 850 m, 48 min, heights rising then falling (a drawn profile);
 * - [TEST_RECORDING]: started after this launch and still open (reads "recording");
 * - [TEST_LEFT_OPEN]: started before this launch and left open, which the sweep ends at its last point;
 * - [TEST_COARSE]: finished, 12 stored points of which 10 carry milliseconds (coarse fixes), so its note shows.
 */
private suspend fun seedTracks(holder: ForagerDatabaseHolder, processStart: Long) {
    val tracks = holder.repositories().tracks
    val day = (processStart / 86_400_000L - 1) * 86_400_000L + 9 * 3_600_000L
    suspend fun put(id: String, start: Long, end: Long?, points: List<TrackPoint>) {
        tracks.create(Track(id = id, name = null, startedAtEpochMillis = start, endedAtEpochMillis = null, points = emptyList())).getOrThrow()
        if (points.isNotEmpty()) tracks.appendPoints(id, points).getOrThrow()
        if (end != null) tracks.end(id, end).getOrThrow()
    }
    val longStart = day
    put(TEST_LONG_WALK, longStart, longStart + 130 * 60_000L, (0..30).map { i ->
        TrackPoint(lat = 0.001 + i * 0.0016, lng = 0.002, altitude = null, accuracyMeters = 5f, timestampEpochMillis = longStart + i * 260_000L)
    })
    val shortStart = day + 4 * 3_600_000L
    put(TEST_SHORT_WALK, shortStart, shortStart + 48 * 60_000L, (0..20).map { i ->
        TrackPoint(
            lat = 0.003, lng = 0.001 + i * 0.000382, altitude = 120.0 + (if (i <= 10) i else 20 - i) * 4.0,
            accuracyMeters = 4f, timestampEpochMillis = shortStart + i * 144_000L,
        )
    })
    val coarseStart = day + 6 * 3_600_000L
    put(TEST_COARSE, coarseStart, coarseStart + 30 * 60_000L, (0..11).map { i ->
        TrackPoint(
            lat = 0.004 + i * 0.0001, lng = 0.004, altitude = null, accuracyMeters = 40f,
            timestampEpochMillis = coarseStart + i * 150_000L + if (i < 10) 437L else 0L,
        )
    })
    val leftStart = processStart / 1_000L * 1_000L - 3_600_000L
    put(TEST_LEFT_OPEN, leftStart, null, (0..5).map { i ->
        TrackPoint(lat = 0.005, lng = 0.005 + i * 0.0002, altitude = null, accuracyMeters = 5f, timestampEpochMillis = leftStart + i * 60_000L)
    })
    put(TEST_RECORDING, processStart + 1_000L, null, emptyList())
}
