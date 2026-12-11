package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameMessage
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

/** The follow-up after J's merge (`app-record-small`): items 2 to 4. Item 1 is in step 2's model test. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordSmallTest {

    /**
     * Item 2: a poll that a new one replaced (a Return begins the poll again) and whose read was already under way, ending
     * after the new poll began, does not count its result into the new poll's reads: one failure, not two.
     */
    @Test
    fun aReplacedPollsLateReadDoesNotCount() = runTest {
        var reads = 0
        val ticks = WayBackTicks(
            readTrack = {
                reads++
                // A read the poll's cancel cannot stop once begun (the database's own call).
                withContext(NonCancellable) { delay(100L) }
                Result.failure<Track?>(IllegalStateException("the track could not be read (test)"))
            },
            scope = backgroundScope,
            pollMillis = 1_000L,
            tickMillis = 1_000L,
            onTrack = {},
            onRoute = {},
            log = {},
        )
        ticks.beginPolling("t")
        testScheduler.advanceTimeBy(50L)
        ticks.beginPolling("t") // the Return's read again at once, while the first read is still under way
        testScheduler.advanceTimeBy(200L)
        assertEquals(2, reads, "two reads begun")
        assertEquals(1, ticks.reads.failuresInARow, "the replaced poll's late failure is not counted")
    }

    /**
     * The joined screen's race (app run 48726565840, `aScreenJoiningMidRecordingDrawsTheWayBackFromTheNextFix`): a screen
     * that starts while a recording's return already runs hears the return watch's state before it hears the recording's
     * id. The watch does not change again, so the screen must still take up the return when the id arrives. The order is
     * forced here: the id is handed to the joined screen only after it has heard the watch.
     */
    @Test
    fun aJoinedScreenThatHearsTheReturnBeforeTheRecordingStillShowsTheReturn() = runTest {
        val rig = RecordScreenRig("join-order").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapReturn()
            waitFor("returning") { rig.screen.state.value.returning }

            val heard = MutableStateFlow<String?>(null)
            val joined = rig.newScreen(rig.flags, recordingIdHeard = heard).also { it.start() }
            withContext(Dispatchers.Default) { delay(300L) }
            assertFalse(joined.state.value.returning, "no recording heard yet")
            heard.value = id
            waitFor("the joined screen takes up the return once it hears the recording") {
                joined.state.value.isRecording && joined.state.value.returning
            }
        } finally {
            rig.close()
        }
    }

    /**
     * Item 3: Forager becomes active after the location prompt is answered (as the system's alert makes it), the start
     * goes on, and the notification prompt is answered only after the 1.5 s give-up (the app's own grace): the recording
     * runs, Record works, and W6 and W7 are still told.
     */
    @Test
    fun aNotificationPromptAnsweredAfterTheGiveUpStillTellsW6AndW7() = runTest {
        val rig = RecordScreenRig("notification-after-give-up")
        rig.promptGraceMillis = PROMPT_GRACE_MILLIS
        rig.location.current = LocationState.NOT_DETERMINED
        rig.notifications.current = NotificationState.NOT_DETERMINED
        rig.notifications.answer = NotificationState.OFF
        rig.notifications.answered = CompletableDeferred()
        rig.open()
        try {
            rig.location.whileAsking = { rig.screen.appBecameActive() }
            val first = launch(Dispatchers.Default) { rig.screen.tapRecord() }
            waitFor("recording") { rig.screen.state.value.isRecording }
            waitFor("the notification prompt up") { rig.notifications.requests == 1 }
            withContext(Dispatchers.Default) { delay(PROMPT_GRACE_MILLIS + 500L) }
            assertTrue(rig.screen.state.value.isRecording, "the give-up stopped nothing")
            assertFalse(rig.screen.state.value.starting)
            rig.notifications.answered!!.complete(Unit)
            first.join()
            waitFor("W7, notifications off") { RecordWords.W7_NOTIFICATIONS_OFF in rig.texts() }
            assertTrue(RecordWords.W6_SILENCED_OR_FOCUS in rig.texts(), "W6 once")
            assertEquals(listOf("when-in-use"), rig.location.asked)
            println("RECORD-SCREEN ${platform()} notification prompt answered after the give-up: ${rig.texts()}")
        } finally {
            rig.close()
        }
    }

    /**
     * Item 4, F1 through the real path: J's messages in the frame's own bar ([FrameMessagePost] over [FrameMessages]). The
     * end-not-saved bar waits behind another one that stays; when the end is saved on becoming active it is taken out of the
     * queue, so dismissing the first bar shows nothing after it.
     */
    @Test
    fun theEndNotSavedBarIsWithdrawnFromTheFramesOwnBar() = runTest {
        val bar = FrameMessages()
        val main = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
        val rig = RecordScreenRig("frame-bar-withdraw")
        rig.messagePort = FrameMessagePost(bar, main) {}
        rig.stopFails = true
        rig.endAgainFails = 1
        // W6 already told on this iPhone: with no bar drawn in the test, its long time would never run out ahead of these.
        rig.flags.set(RecordScreenController.W6_SHOWN)
        rig.open()
        try {
            withContext(main.coroutineContext) {
                bar.post(FrameMessage(text = "another piece's bar", withDismiss = true, duration = FrameMessageDuration.UNTIL_DISMISSED))
            }
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("the end-not-saved bar queued") { rig.endAgainCalls.value >= 1 && bar.current?.message?.text == "another piece's bar" }
            rig.screen.appBecameActive()
            waitFor("ended") { rig.read(id).endedAtEpochMillis != null }
            withContext(Dispatchers.Default) { delay(300L) }
            withContext(main.coroutineContext) { bar.current?.handle?.dismiss() }
            withContext(Dispatchers.Default) { delay(200L) }
            assertNull(bar.current, "nothing after the first bar: the end-not-saved bar was withdrawn from the queue")
        } finally {
            rig.close()
            main.cancel()
        }
    }

    /** Item 4, the shown case: the end-not-saved bar showing in the frame's bar is taken down when the end is saved. */
    @Test
    fun theEndNotSavedBarShowingInTheFramesBarIsTakenDown() = runTest {
        val bar = FrameMessages()
        val main = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
        val rig = RecordScreenRig("frame-bar-shown")
        rig.messagePort = FrameMessagePost(bar, main) {}
        rig.stopFails = true
        rig.endAgainFails = 1
        // W6 already told on this iPhone: with no bar drawn in the test, its long time would never run out ahead of these.
        rig.flags.set(RecordScreenController.W6_SHOWN)
        rig.open()
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            val id = rig.screen.state.value.recordingTrackId!!
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("the bar showing") { bar.current?.message?.text == RecordWords.END_NOT_SAVED }
            assertEquals(FrameMessageDuration.UNTIL_DISMISSED, bar.current?.message?.duration)
            rig.screen.appBecameActive()
            waitFor("ended") { rig.read(id).endedAtEpochMillis != null }
            waitFor("the bar taken down") { bar.current?.message?.text != RecordWords.END_NOT_SAVED }
        } finally {
            rig.close()
            main.cancel()
        }
    }
}
