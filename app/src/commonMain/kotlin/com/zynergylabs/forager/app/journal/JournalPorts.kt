package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.model.Track

/**
 * What the Journal reads and does, behind interfaces (RECORD -348): the list from the shared repository after the
 * abandoned-track sweep; delete (`DeleteTrackUseCase`), rename (`RenameTrackUseCase`) and the GPX file (`GpxEncoder`), each
 * Forager's shared code at the pin (c38f2f5e2). Each is nullable: an action with no implementation is not offered at all
 * ("a missing button asks nothing").
 */
fun interface JournalTrackSource {
    /** Every track, after this process's abandoned-track sweep has run (so no track left open by a killed process reads "recording"). */
    suspend fun tracks(): Result<List<Track>>
}

fun interface TrackDelete {
    suspend fun delete(trackId: String): Result<Unit>
}

/** A rename that wrote no row: the track was deleted under it (the follow-up's S2). */
class TrackGone(trackId: String) : Exception("track '$trackId' is gone")

fun interface TrackRename {
    /** [typed] as typed: the shared `RenameTrackUseCase` trims it and saves a blank one as no name. */
    suspend fun rename(trackId: String, typed: String?): Result<Unit>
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

/**
 * Asks for a track's new name (iPhone's alert with a text field): the field holding [text], its placeholder [placeholder],
 * [error] as the alert's message when a save failed (`null` the first time); [onSave] gets what was typed.
 */
fun interface RenamePrompt {
    fun ask(text: String, placeholder: String, error: String?, onSave: (String) -> Unit)
}

/** The actions present in this build; each `null` until its implementation lands. */
class JournalActions(
    val delete: TrackDelete? = null,
    val rename: TrackRename? = null,
    val gpx: GpxFileWriter? = null,
)

