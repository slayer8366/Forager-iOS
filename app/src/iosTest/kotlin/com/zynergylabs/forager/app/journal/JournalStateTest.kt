package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import com.zynergylabs.forager.app.frame.FrameMessage
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Journal's state (pre-build section 2; RECORD -245, -338, -339, -346, -348): the list read, the pending delete with Undo
 * ended by the message bar's own end ([com.zynergylabs.forager.app.frame.FrameMessage.onEnded]), rename, and the share's order
 * (the partial-file line before the share sheet; the file removed whatever the sheet says). Through the state's own entry
 * points, with the frame's real message queue. On the simulator.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class JournalStateTest {
    private fun track(id: String, start: Long, ended: Boolean = true, name: String? = null) =
        Track(id = id, name = name, startedAtEpochMillis = start, endedAtEpochMillis = if (ended) start + 1 else null, points = emptyList())

    private object Texts : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
        override val unit = DistanceUnit.KILOMETERS
        override val decimalSeparator = '.'
    }

    private class Rig(scope: TestScope, var stored: List<Track>) {
        val messages = FrameMessages()
        /** When set, the next read waits for it (a read that started before a delete's write, S9). */
        var slowRead: CompletableDeferred<List<Track>>? = null
        var reads = 0
        /** When set, each rename waits for it before answering. */
        var renameGate: CompletableDeferred<Unit>? = null
        /** The track was deleted under the rename: the shared rename wrote no row (the follow-up's S2). */
        var renameGone = false
        /** When set, the share sheet stays open: its answer is kept in [heldShare]. */
        var holdShare = false
        var heldShare: ((FrameShareResult) -> Unit)? = null
        /** When set, the share seam throws instead of answering (F3). */
        var shareThrows = false
        /** Saves of prompts past [maxPrompts], still open. */
        val openPrompts = mutableListOf<(String) -> Unit>()
        val deleted = mutableListOf<String>()
        var deleteFails = false
        val renamed = mutableListOf<Pair<String, String?>>()
        var renameFails = false
        /** Renames that fail before the next succeeds (ignored while [renameFails]). */
        var renameFailures = 0
        var typed = ""
        /** What is typed into each prompt, in order; [typed] when not given. */
        var typedEach: List<String> = emptyList()
        var prompts = 0
        var maxPrompts = 10
        fun typedAt(n: Int) = typedEach.getOrNull(n - 1) ?: typed
        val events = mutableListOf<String>()
        var file: GpxFile = GpxFile.Written("/tmp/t.gpx", fullRecordMissing = false)
        var shareResult = FrameShareResult.CANCELLED
        var writtenIn: String? = null
        /** A recording started, or a recording's end stored, elsewhere in the process (the follow-up's recording item). */
        val recordingChanges = MutableSharedFlow<String>()
        val state = JournalState(
            source = JournalTrackSource { reads++; Result.success(slowRead?.let { slowRead = null; it.await() } ?: stored) },
            actions = JournalActions(
                delete = TrackDelete { id ->
                    if (deleteFails) Result.failure(IllegalStateException("test")) else {
                        deleted += id
                        stored = stored.filter { it.id != id }
                        Result.success(Unit)
                    }
                },
                rename = TrackRename { id, name ->
                    renameGate?.await()
                    if (renameGone) Result.failure(TrackGone(id)) else if (renameFails || renameFailures-- > 0) Result.failure(IllegalStateException("test")) else {
                        // The shared RenameTrackUseCase gets the typed text as it is and applies the rule itself; this stand-in
                        // stores what that rule would.
                        renamed += id to name
                        val name = name?.trim()?.takeIf { it.isNotEmpty() }
                        stored = stored.map { if (it.id == id) it.copy(name = name) else it }
                        Result.success(Unit)
                    }
                },
                gpx = GpxFileWriter { events += "write"; writtenIn = currentCoroutineContext()[CoroutineName]?.name; file },
            ),
            messages = messages,
            share = object : FrameShare {
                override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
                    events += "share:${messages.current?.message?.text ?: "no bar"}"
                    if (shareThrows) error("UI test: the share seam threw")
                    if (holdShare) heldShare = onFinished else onFinished(shareResult)
                }
            },
            remover = SharedFileRemover { events += "remove:$it" },
            prompt = RenamePrompt { text, placeholder, error, onSave ->
                events += "prompt:$text:$placeholder:$error"
                if (++prompts <= maxPrompts) onSave(typedAt(prompts)) else openPrompts += onSave
            },
            texts = Texts,
            scope = scope,
            log = {},
            writeContext = CoroutineName("journal-file-test") + StandardTestDispatcher(scope.testScheduler),
            recordingChanges = recordingChanges,
        )
    }

    @Test
    fun theListIsNewestFirstAndNothingIsListedBeforeAReadSucceeds() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("c", 3), track("b", 2)))
        assertNull(rig.state.shown)
        rig.state.load()
        advanceUntilIdle()
        assertEquals(listOf("c", "b", "a"), rig.state.shown?.map { it.id })
    }

    @Test
    fun aDeleteHidesTheRowAndPostsTrackDeletedWithUndoForTheLongTime() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete("a")
        assertEquals(listOf("b"), rig.state.shown?.map { it.id })
        val bar = rig.messages.current?.message
        assertEquals("Track deleted", bar?.text)
        assertEquals("Undo", bar?.actionLabel)
        assertEquals(FrameMessageDuration.LONG, bar?.duration)
        advanceUntilIdle()
        assertTrue(rig.deleted.isEmpty(), "nothing is written while the bar shows")
    }

    @Test
    fun undoBringsTheRowBackAndWritesNothing() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete("a")
        rig.messages.performAction()
        advanceUntilIdle()
        assertEquals(listOf("b", "a"), rig.state.shown?.map { it.id })
        assertTrue(rig.deleted.isEmpty())
    }

    @Test
    fun theBarsEndWritesTheDelete() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete("a")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(listOf("a"), rig.deleted)
        assertEquals(listOf("b"), rig.state.shown?.map { it.id })
        assertEquals(listOf("b"), rig.state.tracks?.map { it.id })
    }

    @Test
    fun aSecondDeleteEndsTheFirstsBarWhichWritesTheFirst() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2), track("c", 3)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete("a")
        rig.state.delete("b")
        advanceUntilIdle()
        assertEquals(listOf("a"), rig.deleted)
        assertEquals(listOf("c"), rig.state.shown?.map { it.id })
    }

    @Test
    fun aFailedWriteBringsTheRowBackWithTheLine() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.deleteFails = true
        rig.state.delete("a")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(listOf("a"), rig.state.shown?.map { it.id })
        assertEquals("Couldn't delete track.", rig.state.errorMessage)
    }

    @Test
    fun aTrackStillRecordingIsNeverDeleted() = runTest {
        val rig = Rig(this, listOf(track("r", 1, ended = false)))
        rig.state.load(); advanceUntilIdle()
        assertFalse(rig.state.canDelete(rig.state.track("r")!!))
        rig.state.delete("r")
        assertNull(rig.messages.current)
        assertEquals(listOf("r"), rig.state.shown?.map { it.id })
    }

    @Test
    fun renameAsksWithTheNameAndTheStartTimeAndHandsTheTypedTextToTheSharedRule() = runTest {
        val rig = Rig(this, listOf(track("a", 7, name = "Old")))
        rig.state.load(); advanceUntilIdle()
        rig.typed = "  Ridge loop "
        rig.state.rename("a")
        advanceUntilIdle()
        assertEquals("prompt:Old:DATE(7):null", rig.events.first())
        assertEquals("a" to "  Ridge loop ", rig.renamed.last(), "the typed text, untrimmed, for the shared RenameTrackUseCase")
        assertEquals("Ridge loop", rig.state.track("a")?.name)
        rig.typed = "   "
        rig.state.rename("a")
        advanceUntilIdle()
        assertEquals("prompt:Ridge loop:DATE(7):null", rig.events.last())
        assertNull(rig.state.track("a")?.name)
    }

    // The owner, 2026-12-08: "Keep the prompt open, error inside (Recommended)". Apple's alert closes on Save, so a failed
    // rename asks again at once, the typed name kept and "Couldn't rename track." as the alert's message; no line on the list.
    @Test
    fun aFailedRenameAsksAgainWithTheTypedNameAndTheLine() = runTest {
        val rig = Rig(this, listOf(track("a", 7, name = "Old")))
        rig.state.load(); advanceUntilIdle()
        rig.renameFails = true
        rig.typedEach = listOf("New")
        rig.maxPrompts = 1
        rig.state.rename("a")
        advanceUntilIdle()
        assertEquals(listOf("prompt:Old:DATE(7):null", "prompt:New:DATE(7):Couldn't rename track."), rig.events)
        assertNull(rig.state.errorMessage, "a failed rename put its line above the list")
        assertEquals("Old", rig.state.track("a")?.name)
    }

    @Test
    fun aRenameSavedFromTheSecondPromptIsWritten() = runTest {
        val rig = Rig(this, listOf(track("a", 7, name = "Old")))
        rig.state.load(); advanceUntilIdle()
        rig.renameFailures = 1
        rig.typedEach = listOf("New", "Newer")
        rig.state.rename("a")
        advanceUntilIdle()
        assertEquals(listOf("prompt:Old:DATE(7):null", "prompt:New:DATE(7):Couldn't rename track."), rig.events)
        assertEquals("Newer", rig.state.track("a")?.name)
        assertNull(rig.state.errorMessage)
    }

    @Test
    fun aPartialFilePostsItsLineBeforeTheShareSheetAndTheFileIsRemovedAfter() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.file = GpxFile.Written("/tmp/a.gpx", fullRecordMissing = true)
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(
            listOf("write", "share:Couldn't add the full GPS record. This file has the track only. Share again to retry.", "remove:/tmp/a.gpx"),
            rig.events,
        )
    }

    @Test
    fun aWholeFileGoesStraightToTheShareSheet() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(listOf("write", "share:no bar", "remove:/tmp/t.gpx"), rig.events)
    }

    @Test
    fun aFileNotWrittenSaysSoUntilDismissedAndNoShareSheetOpens() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.file = GpxFile.NotWritten(IllegalStateException("disk full"))
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(listOf("write"), rig.events)
        assertEquals("Couldn't create the GPX file to share. Check that your iPhone has free space, then try again.", rig.messages.current?.message?.text)
        assertEquals(FrameMessageDuration.UNTIL_DISMISSED, rig.messages.current?.message?.duration)
        assertNull(rig.state.sharing)
    }

    @Test
    fun aShareSheetThatCouldNotOpenSaysSoAndTheFileIsStillRemoved() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.shareResult = FrameShareResult.FAILED
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(listOf("write", "share:no bar", "remove:/tmp/t.gpx"), rig.events)
        assertEquals("Couldn't open sharing. Try again.", rig.messages.current?.message?.text)
    }

    // The review's S5: a delete asked while another bar shows (an error kept until dismissed) does not hide its row until its
    // own "Track deleted" with Undo is the bar shown; its time and its write wait for that too.
    @Test
    fun aDeleteBehindAnotherBarKeepsItsRowUntilItsOwnBarShows() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        val error = rig.messages.post(FrameMessage("an error", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
        rig.state.delete("a")
        assertEquals("an error", rig.messages.current?.message?.text)
        assertEquals(listOf("b", "a"), rig.state.shown?.map { it.id }, "the row left with no Undo to be seen")
        error.dismiss()
        assertEquals("Track deleted", rig.messages.current?.message?.text)
        assertEquals(listOf("b"), rig.state.shown?.map { it.id }, "the row stayed once its Undo bar showed")
        advanceUntilIdle()
        assertTrue(rig.deleted.isEmpty())
        rig.messages.performAction()
        advanceUntilIdle()
        assertEquals(listOf("b", "a"), rig.state.shown?.map { it.id })
        assertTrue(rig.deleted.isEmpty())
    }

    @Test
    fun aSecondDeleteWhileTheFirstWaitsBehindAnotherBarWritesNeither() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2), track("c", 3)))
        rig.state.load(); advanceUntilIdle()
        val error = rig.messages.post(FrameMessage("an error", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
        rig.state.delete("a")
        rig.state.delete("b")
        advanceUntilIdle()
        assertTrue(rig.deleted.isEmpty(), "a delete was written before its Undo was ever shown")
        assertEquals(listOf("c", "b", "a"), rig.state.shown?.map { it.id })
        error.dismiss()
        assertEquals(listOf("c", "b"), rig.state.shown?.map { it.id }, "a's bar shows first, a alone hidden")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(listOf("a"), rig.deleted)
        assertEquals("Track deleted", rig.messages.current?.message?.text)
        assertEquals(listOf("c"), rig.state.shown?.map { it.id }, "b's bar shows next, b hidden")
    }

    // The review's S9: a read that began before a delete was written must not bring the deleted track back.
    @Test
    fun aReadThatStartedBeforeADeleteWasWrittenDoesNotBringTheTrackBack() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        val before = rig.stored
        val slow = CompletableDeferred<List<Track>>()
        rig.slowRead = slow
        rig.state.load()
        advanceUntilIdle()
        rig.state.delete("a")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(listOf("a"), rig.deleted)
        slow.complete(before)
        advanceUntilIdle()
        assertEquals(listOf("b"), rig.state.shown?.map { it.id }, "the stale read put the deleted track back")
        assertEquals(listOf("b"), rig.state.tracks?.map { it.id })
    }

    // The review's S4: the file is written in the work context, never on the caller's (the main thread's).
    @Test
    fun theFileIsWrittenInTheWorkContext() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals("journal-file-test", rig.writtenIn)
        assertEquals(listOf("write", "share:no bar", "remove:/tmp/t.gpx"), rig.events)
    }

    // The follow-up's S1: a read dropped by a later write is followed by one fresh read, so a rename's new title shows even
    // when another track's delete is written while the rename's reload is in flight. The delete FAILS (F2, RECORD -374): its
    // write still starts while the slow read is out, so that read is dropped, but a failed delete reads nothing afterwards,
    // so only the dropped read's own fresh read can bring the new title (plant 4 left it green while the delete succeeded).
    @Test
    fun aRenamesTitleShowsWhenADeleteIsWrittenDuringItsReload() = runTest {
        val rig = Rig(this, listOf(track("a", 1, name = "Old"), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        val slow = CompletableDeferred<List<Track>>()
        rig.slowRead = slow
        rig.typed = "New"
        rig.maxPrompts = 1
        rig.state.rename("a")
        advanceUntilIdle()
        // The delete asked only once the rename's read is out, so its write starts after that read whether it is written at
        // its bar's end or at once (plant 1): with plant 1 in the same plant, an earlier delete never overtook the read.
        rig.deleteFails = true
        rig.state.delete("b")
        advanceUntilIdle()
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(DELETE_FAILED, rig.state.errorMessage, "the delete did not fail as the rig was told")
        slow.complete(rig.stored)
        advanceUntilIdle()
        assertEquals("New", rig.state.track("a")?.name, "the list kept the old title")
        assertEquals(listOf("b", "a"), rig.state.shown?.map { it.id })
    }

    // F2: exactly one fresh read after the dropped one. The overtaking delete fails, so it reads nothing itself; the reads are
    // the first, the dropped one and the fresh one, and they stop there.
    @Test
    fun aDroppedReadIsFollowedByOneFreshReadAndNoMore() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        assertEquals(1, rig.reads)
        val slow = CompletableDeferred<List<Track>>()
        rig.slowRead = slow
        rig.state.load()
        advanceUntilIdle()
        rig.deleteFails = true
        rig.state.delete("a")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(2, rig.reads, "the failed delete read the list")
        rig.stored = rig.stored + track("c", 3)
        slow.complete(listOf(track("a", 1), track("b", 2)))
        advanceUntilIdle()
        assertEquals(3, rig.reads, "not exactly one fresh read after the dropped one")
        assertEquals(listOf("c", "b", "a"), rig.state.shown?.map { it.id }, "the fresh read's list is not shown")
        advanceUntilIdle()
        assertEquals(3, rig.reads, "the reads did not stop")
    }

    @Test
    fun aWrittenDeleteIsFollowedByAFreshRead() = runTest {
        val rig = Rig(this, listOf(track("a", 1), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        rig.stored = rig.stored + track("c", 3)
        rig.state.delete("a")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        assertEquals(listOf("c", "b"), rig.state.shown?.map { it.id }, "no read after the delete was written")
    }

    // The follow-up's S2: a rename of a track deleted while its prompt was open is not asked again; the row is gone.
    @Test
    fun aRenameOfATrackGoneUnderItIsNotAskedAgain() = runTest {
        val rig = Rig(this, listOf(track("a", 1, name = "Old"), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        rig.renameGone = true
        rig.stored = rig.stored.filter { it.id != "a" }
        rig.typed = "New"
        rig.state.rename("a")
        advanceUntilIdle()
        assertEquals(listOf("prompt:Old:DATE(1):null"), rig.events, "a gone track's rename was asked again")
        assertNull(rig.state.errorMessage)
        assertEquals(listOf("b"), rig.state.shown?.map { it.id }, "the list was not read again")
    }

    @Test
    fun aFailedRenameIsNotAskedAgainOnceItsTrackHasLeftTheList() = runTest {
        val rig = Rig(this, listOf(track("a", 1, name = "Old"), track("b", 2)))
        rig.state.load(); advanceUntilIdle()
        rig.renameFails = true
        rig.renameGate = CompletableDeferred()
        rig.typed = "New"
        rig.maxPrompts = 1
        rig.state.rename("a")
        advanceUntilIdle()
        rig.state.delete("a")
        rig.messages.current?.let { rig.messages.expire(it) }
        advanceUntilIdle()
        rig.renameGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("prompt:Old:DATE(1):null"), rig.events, "a deleted track's rename was asked again")
    }

    // The follow-up: a failed rename's prompt is not stacked on another track's prompt opened meanwhile.
    @Test
    fun aFailedRenameIsNotAskedAgainOverAnotherTracksOpenPrompt() = runTest {
        val rig = Rig(this, listOf(track("a", 1, name = "A"), track("b", 2, name = "B")))
        rig.state.load(); advanceUntilIdle()
        rig.renameFails = true
        rig.renameGate = CompletableDeferred()
        rig.typed = "New"
        rig.maxPrompts = 1
        rig.state.rename("a")
        advanceUntilIdle()
        rig.state.rename("b")
        advanceUntilIdle()
        rig.renameGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf("prompt:A:DATE(1):null", "prompt:B:DATE(2):null"), rig.events, "a's prompt came back over b's")
    }

    // The follow-up: a second Share of a track while its share sheet is still open starts no second file.
    @Test
    fun aSecondShareWhileTheShareSheetIsOpenStartsNothing() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.holdShare = true
        rig.state.share("a")
        advanceUntilIdle()
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(listOf("write", "share:no bar"), rig.events)
        rig.heldShare?.invoke(FrameShareResult.CANCELLED)
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(listOf("write", "share:no bar", "remove:/tmp/t.gpx", "write", "share:no bar"), rig.events)
    }

    // F3 (RECORD -374): a share seam that throws must not leave Share dead for the process: the sheet is taken as failed,
    // the file is removed, the bar says so, and the next Share starts again.
    @Test
    fun aShareSeamThatThrowsLeavesShareWorkingAndRemovesTheFile() = runTest {
        val rig = Rig(this, listOf(track("a", 1)))
        rig.state.load(); advanceUntilIdle()
        rig.shareThrows = true
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(listOf("write", "share:no bar", "remove:/tmp/t.gpx"), rig.events, "the file was not removed after the throw")
        assertEquals(SHARING_FAILED, rig.messages.current?.message?.text)
        rig.shareThrows = false
        rig.messages.current?.let { rig.messages.expire(it) }
        rig.state.share("a")
        advanceUntilIdle()
        assertEquals(
            listOf("write", "share:no bar", "remove:/tmp/t.gpx", "write", "share:no bar", "remove:/tmp/t.gpx"),
            rig.events,
            "Share stayed dead after the throw",
        )
    }

    @Test
    fun anActionWithNoImplementationIsNotOffered() = runTest {
        val state = JournalState(
            source = JournalTrackSource { Result.success(listOf(track("a", 1))) },
            actions = JournalActions(),
            messages = FrameMessages(),
            share = object : FrameShare {
                override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = error("not offered")
            },
            remover = SharedFileRemover { },
            prompt = null,
            texts = Texts,
            scope = this,
            log = {},
        )
        state.load(); advanceUntilIdle()
        val a = state.track("a")!!
        assertFalse(state.canShare())
        assertFalse(state.canRename())
        assertFalse(state.canDelete(a))
        assertTrue(trackMenuItems(a, state).isEmpty())
    }

    // The follow-up's recording item: with the Journal shown, a recording that ends elsewhere (the holder's halt, any end
    // but Maps' Stop) turns its row from "recording" to its figures, and one that starts adds its "recording" row, without
    // leaving the tab. Android reloads on the service's report that it stored the end (TrackRecordingViewModel.kt:376-379,
    // :424-425 at c38f2f5e2).
    @Test
    fun aRecordingEndingOrStartingElsewhereWhileShownReadsTheListAgain() = runTest {
        val rig = Rig(this, listOf(track("a", 1, ended = false), track("b", 0)))
        rig.state.load(); advanceUntilIdle()
        val follow = launch { rig.state.followRecording() }
        advanceUntilIdle()
        assertEquals(RECORDING_ROW_LINE, trackSubtitle(rig.state.track("a")!!, Texts))
        rig.stored = listOf(track("a", 1), track("b", 0))
        rig.recordingChanges.emit("a")
        advanceUntilIdle()
        val ended = rig.state.track("a")!!
        assertNotEquals(RECORDING_ROW_LINE, trackSubtitle(ended, Texts), "the ended recording still reads 'recording'")
        assertTrue(rig.state.canDelete(ended), "the ended recording still cannot be deleted")
        rig.stored = listOf(track("c", 2, ended = false)) + rig.stored
        rig.recordingChanges.emit("c")
        advanceUntilIdle()
        assertEquals(listOf("c", "a", "b"), rig.state.shown?.map { it.id }, "the started recording's row was not added")
        assertEquals(RECORDING_ROW_LINE, trackSubtitle(rig.state.track("c")!!, Texts))
        follow.cancel()
    }

    // The same, through S1's last-read-wins path: a read already in flight when the recording ends (the page shown again)
    // and answering late with the old list does not put "recording" back.
    @Test
    fun aRecordingsEndDuringASlowerReadLeavesTheNewerList() = runTest {
        val rig = Rig(this, listOf(track("a", 1, ended = false)))
        rig.state.load(); advanceUntilIdle()
        val follow = launch { rig.state.followRecording() }
        advanceUntilIdle()
        val slow = CompletableDeferred<List<Track>>()
        rig.slowRead = slow
        rig.state.load()
        advanceUntilIdle()
        rig.stored = listOf(track("a", 1))
        rig.recordingChanges.emit("a")
        advanceUntilIdle()
        slow.complete(listOf(track("a", 1, ended = false)))
        advanceUntilIdle()
        assertNotEquals(RECORDING_ROW_LINE, trackSubtitle(rig.state.track("a")!!, Texts), "the older read put 'recording' back")
        follow.cancel()
    }
}
