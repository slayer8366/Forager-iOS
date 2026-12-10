@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.data.setProtectionClassC
import com.zynergylabs.forager.app.data.repository.RoomKeptTrackPathRepository
import com.zynergylabs.forager.app.domain.DeleteTrackUseCase
import com.zynergylabs.forager.app.domain.GpxEncoder
import com.zynergylabs.forager.app.domain.NETWORK_FIX_EXCLUSION_RULES
import com.zynergylabs.forager.app.domain.NoSeaLevelConverter
import com.zynergylabs.forager.app.domain.RenameTrackUseCase
import com.zynergylabs.forager.app.domain.gpxExportFileName
import com.zynergylabs.forager.app.domain.gpxHeightsAboveSeaLevel
import com.zynergylabs.forager.app.domain.model.GpxDocument
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPointRecord
import kotlinx.cinterop.ObjCObjectVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.Foundation.NSData
import platform.Foundation.NSDataWritingAtomic
import platform.Foundation.NSDataWritingFileProtectionCompleteUntilFirstUserAuthentication
import platform.Foundation.NSDate
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSTimeZone
import platform.Foundation.create
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.localTimeZone
import platform.Foundation.writeToFile

/**
 * Delete through Forager's shared rule (RECORD -348, Q-J10; Forager -2317): `DeleteTrackUseCase` over the process's
 * repositories, the track's path first copied into any journal entry keeping it, the waypoints dropped on it detached, then
 * the track and its points deleted, as Android does.
 */
fun sharedTrackDelete(holder: ForagerDatabaseHolder) = TrackDelete { id ->
    val repositories = holder.repositories()
    DeleteTrackUseCase(
        repositories.tracks,
        repositories.waypoints,
        RoomKeptTrackPathRepository(repositories.database.cartographyEntryDao()),
    )(id)
}

/**
 * Rename through Forager's shared rule (`RenameTrackUseCase`, c38f2f5e2): the typed text trimmed, a blank one saved as no
 * name; [TrackGone] when the track no longer exists (the follow-up's S2).
 */
fun sharedTrackRename(holder: ForagerDatabaseHolder) = TrackRename { id, typed ->
    val tracks = holder.repositories().tracks
    // Forager's rename is a one-column UPDATE that reports no row count (TrackDao.updateName; RoomTrackRepository.rename at
    // c38f2f5e2), so a rename of a deleted track succeeds having written nothing; the track is read back to tell (S2).
    RenameTrackUseCase(tracks)(id, typed).mapCatching {
        // PLANT 5: the track not read back; a rename of a gone track reads as written.
    }
}

/**
 * The GPX file through Forager's shared writer (RECORD -348: "Shared writer + own printer", "No heights for now"; Forager
 * -2317), as Android's share writes it (`TrackExportPanel.exportAndShareTrack`, `TrackGpxExporter.write`):
 * - the track as the list shows it, its waypoints (those dropped on it), and its full record; a full record that cannot be
 *   read is logged and left out, and the file says it is partial ([GpxFile.Written.fullRecordMissing]);
 * - heights through `gpxHeightsAboveSeaLevel` with `NoSeaLevelConverter`, so `<trkpt>` and `<wpt>` carry no `<ele>`, as on
 *   an Android phone that cannot convert; the full record keeps the raw heights;
 * - `NETWORK_FIX_EXCLUSION_RULES` on the record, `GpxEncoder.encode`, the bytes as UTF-8;
 * - the name `gpxExportFileName` gives for the track's start in the phone's zone, in [folder].
 * A file that cannot be written is [GpxFile.NotWritten].
 */
class IosGpxFileWriter(
    private val holder: ForagerDatabaseHolder,
    private val folder: () -> String = ::sharedTracksFolder,
    private val zone: () -> NSTimeZone = { NSTimeZone.localTimeZone },
    /** The full record's read; test mode replaces it to make a partial file. */
    private val fullRecord: (suspend (String) -> Result<List<TrackPointRecord>>)? = null,
    /**
     * The protection call (the review's S10): class C, the database folder's (`setProtectionClassC`), set explicitly on
     * the folder and on each file; a file whose class cannot be set is removed and not shared.
     */
    private val protect: (path: String, record: MutableSet<String>) -> Unit = ::setProtectionClassC,
) : GpxFileWriter {
    /** Every path whose class-C call succeeded, for the simulator test (the class cannot be read back there). */
    internal val protectionSetOn = mutableSetOf<String>()

    override suspend fun write(track: Track): GpxFile {
        val repositories = holder.repositories()
        val recordRead = (fullRecord ?: { id -> repositories.tracks.getFullRecord(id) })(track.id)
            .onFailure { println("JOURNAL: couldn't load track ${track.id}'s full record; exporting without it ($it)") }
        val waypoints = repositories.waypoints.getForTrack(track.id).getOrElse { return GpxFile.NotWritten(it) }
        // PLANT 2: the heights not converted, so raw heights reach <ele>.
        val (shownTrack, shownWaypoints) = track to waypoints
        val text = GpxEncoder.encode(
            GpxDocument(
                track = shownTrack,
                waypoints = shownWaypoints,
                fullRecord = recordRead.getOrDefault(emptyList()),
                exclusionRules = NETWORK_FIX_EXCLUSION_RULES,
            ),
        )
        val name = gpxExportFileName(track.startedAtEpochMillis) { millis ->
            zone().secondsFromGMTForDate(NSDate.dateWithTimeIntervalSince1970(millis / 1_000.0)).toInt()
        }
        val dir = folder()
        val path = "$dir/$name"
        writeUtf8(path, text)?.let { return GpxFile.NotWritten(it) }
        return try {
            protect(dir, protectionSetOn)
            protect(path, protectionSetOn)
            GpxFile.Written(path, fullRecordMissing = recordRead.isFailure)
        } catch (e: Throwable) {
            NSFileManager.defaultManager.removeItemAtPath(path, null)
            GpxFile.NotWritten(e)
        }
    }
}

/** Writes [text] as UTF-8 to [path], its folder made first; the error, or `null` when written. */
internal fun writeUtf8(path: String, text: String): Throwable? = memScoped {
    val error = alloc<ObjCObjectVar<NSError?>>()
    val folder = path.substringBeforeLast('/')
    if (!NSFileManager.defaultManager.createDirectoryAtPath(folder, withIntermediateDirectories = true, attributes = null, error = error.ptr)) {
        return@memScoped IllegalStateException("could not make $folder: ${error.value?.localizedDescription}")
    }
    val bytes = text.encodeToByteArray()
    val data = if (bytes.isEmpty()) NSData() else bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
    if (data.writeToFile(path, options = NSDataWritingAtomic or NSDataWritingFileProtectionCompleteUntilFirstUserAuthentication, error = error.ptr)) null
    else IllegalStateException("could not write $path: ${error.value?.localizedDescription}")
}
