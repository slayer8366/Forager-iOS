package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.journal.DistanceUnit
import com.zynergylabs.forager.app.journal.JournalActions
import com.zynergylabs.forager.app.journal.JournalState
import com.zynergylabs.forager.app.journal.JournalTexts
import com.zynergylabs.forager.app.journal.JournalTrackSource
import com.zynergylabs.forager.app.journal.RECORDING_ROW_LINE
import com.zynergylabs.forager.app.journal.SharedFileRemover
import com.zynergylabs.forager.app.journal.journalRecordingChanges
import com.zynergylabs.forager.app.journal.trackSubtitle
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/**
 * The Journal follow-up's reviewer's F1 for J, and the halt item taken from J's own list (the planner, 2026-12-10): an end
 * stored later is reported to the process's watches, so an open Journal follows it; a halt whose end is not written is kept
 * for a silent retry. Android: `TrackRecordingService.kt:310-315`, `:375`, `TrackRecordingEndFailures.kt:59` at Forager
 * `stop-end-route` c5d4fb5c3.
 */
class RecordEndsReportedTest {
    private object Texts : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
        override val unit = DistanceUnit.KILOMETERS
        override val decimalSeparator = '.'
    }

    /** A failed end: the open Journal's row reads "recording"; Forager active again, the retry stores it, the row shows figures. */
    @Test
    fun anEndStoredLaterTurnsTheOpenJournalsRowToItsFigures() = runTest {
        val rig = RecordScreenRig("journal-follows").apply { stopFails = true; endAgainFails = 1; open() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val journal = JournalState(
                source = JournalTrackSource { rig.repositories.tracks.getAll() },
                actions = JournalActions(),
                messages = FrameMessages(),
                share = object : FrameShare {
                    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.CANCELLED)
                },
                remover = SharedFileRemover { },
                prompt = null,
                texts = Texts,
                scope = scope,
                log = { println("RECORD-SCREEN journal: $it") },
                recordingChanges = journalRecordingChanges(rig.alerts.watches),
            )
            journal.load()
            waitFor("the Journal's first read") { journal.tracks != null }
            scope.launch(start = CoroutineStart.UNDISPATCHED) { journal.followRecording() }
            fun line(id: String) = journal.track(id)?.let { trackSubtitle(it, Texts) }

            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..3).forEach { rig.send(it) }
            rig.takeInFixes() // three points are written only at the Stop or the halt (the 20-point or 30 s flush)
            waitFor("the Journal's row reads recording") { line(id) == RECORDING_ROW_LINE }
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("the end not saved") { RecordWords.END_NOT_SAVED in rig.texts() }
            settle()
            assertEquals(RECORDING_ROW_LINE, line(id), "still recording in the Journal: the end is not stored")

            rig.screen.appBecameActive()
            waitFor("the row turns to its figures, the tab never left") { line(id).let { it != null && it != RECORDING_ROW_LINE } }
            println("RECORD-SCREEN ${platform()} the Journal followed the later end: '${line(id)}'")
        } finally {
            scope.cancel()
            rig.close()
        }
    }

    /** A halt whose end is not written: nothing more said, kept from W5, and ended when Forager is next active. */
    @Test
    fun aHaltWhoseEndIsNotWrittenIsEndedSilentlyWhenForagerIsActiveAgain() = runTest {
        val rig = RecordScreenRig("halt-end-fails").apply { haltEndFails = true; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            (1..3).forEach { rig.send(it) }
            rig.takeInFixes() // three points are written only at the Stop or the halt (the 20-point or 30 s flush)
            rig.deny()
            waitFor("told why") { RecordWords.LOCATION_LOST in rig.texts() }
            waitFor("not recording") { !rig.screen.state.value.isRecording }
            waitFor("kept for the retry, and from W5") { rig.flags.isSet("record.end-failed.$id") }
            assertNull(rig.read(id).endedAtEpochMillis, "the halt's end was not written")

            // A relaunch's W5 now would not be about it (the flag), and nothing more is said in this process.
            rig.abandonedEnded = listOf(id)
            rig.newScreen(rig.flags).start()
            settle()
            assertFalse(RecordWords.W5_CLOSED_DURING_RECORDING in rig.texts(), "W5 told of a halted track")
            assertFalse(RecordWords.END_NOT_SAVED in rig.texts(), "a halt says nothing about its end")
        } finally {
            rig.close()
        }
    }

    /** The same halt, Forager active again: the end is written, silently, and reported. */
    @Test
    fun aHaltedTracksEndIsWrittenOnBecomingActive() = runTest {
        val rig = RecordScreenRig("halt-end-retried").apply { haltEndFails = true; open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.deny()
            waitFor("kept for the retry") { rig.flags.isSet("record.end-failed.$id") }
            rig.screen.appBecameActive()
            waitFor("ended") { rig.read(id).endedAtEpochMillis != null }
            assertFalse(rig.flags.isSet("record.end-failed.$id"))
            assertFalse(RecordWords.END_NOT_SAVED in rig.texts())
        } finally {
            rig.close()
        }
    }

    private suspend fun settle() = withContext(Dispatchers.Default) { delay(400L) }
}
