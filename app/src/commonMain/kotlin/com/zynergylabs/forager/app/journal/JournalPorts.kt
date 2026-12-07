package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.model.Track

/**
 * What the Journal reads and does, behind interfaces (RECORD -348): the list from the shared repository after the
 * abandoned-track sweep; delete, rename and the GPX file each wait on a Forager pin (delete and the writer move into
 * `:shared` in Forager -2314; rename's repository call is on `records-track-rows-rename`), so each is nullable, and an
 * action whose implementation is absent is not offered at all ("a missing button asks nothing").
 */
fun interface JournalTrackSource {
    /** Every track, after this process's abandoned-track sweep has run (so no track left open by a killed process reads "recording"). */
    suspend fun tracks(): Result<List<Track>>
}

fun interface TrackDelete {
    suspend fun delete(trackId: String): Result<Unit>
}

fun interface TrackRename {
    /** [name] already trimmed, `null` for no name (Android's `RenameTrackUseCase`; see [renamedTo]). */
    suspend fun rename(trackId: String, name: String?): Result<Unit>
}

/** What writing a track's GPX file came to. */
sealed interface GpxFile {
    /** Written at [path]; [fullRecordMissing] when the full record could not be read and the file holds the shown track only. */
    data class Written(val path: String, val fullRecordMissing: Boolean) : GpxFile

    data class NotWritten(val error: Throwable) : GpxFile
}

fun interface GpxFileWriter {
    suspend fun write(track: Track): GpxFile
}

/** Removes a shared file once the share sheet is done with it. */
fun interface SharedFileRemover {
    fun remove(path: String)
}

/** Asks for a track's new name (iPhone's alert with a text field); [onSave] gets what was typed. */
fun interface RenamePrompt {
    fun ask(currentName: String?, placeholder: String, onSave: (String) -> Unit)
}

/** The actions present in this build; each `null` until its implementation lands. */
class JournalActions(
    val delete: TrackDelete? = null,
    val rename: TrackRename? = null,
    val gpx: GpxFileWriter? = null,
)

/** Android's `RenameTrackUseCase` rule: trimmed; empty or blank saves as no name, so the track reads its start time again. */
fun renamedTo(typed: String?): String? = typed?.trim()?.takeIf { it.isNotEmpty() }
