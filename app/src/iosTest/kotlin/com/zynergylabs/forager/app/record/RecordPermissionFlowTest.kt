package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.platform
import com.zynergylabs.forager.app.record.RecordScreenRig.Companion.waitFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

/**
 * The permission flow and the message bar's words, through the controller on the simulator (report sections 3, 4 and
 * 11.3, tests 3 to 10). Location and notification states come from doubles (the injected adapter); every string is
 * compared with the approved one exactly (RECORD -306).
 */
class RecordPermissionFlowTest {

    /** Test 3: not asked yet: the While Using prompt, then the recording starts with no second tap. */
    @Test
    fun notAskedYetAsksThenStartsWithNoSecondTap() = runTest {
        val rig = RecordScreenRig("not-asked").apply { open() }
        try {
            rig.location.current = LocationState.NOT_DETERMINED
            rig.location.answerToWhenInUse = LocationState.ALLOWED_PRECISE
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            assertEquals(listOf("when-in-use"), rig.location.asked)
        } finally {
            rig.close()
        }
    }

    /** Test 4: refused, Location Services off, restricted: nothing starts; each its own words; a button only where it helps. */
    @Test
    fun refusedServicesOffAndRestrictedStartNothingAndSayWhy() = runTest {
        val rig = RecordScreenRig("refused").apply { open() }
        try {
            val cases = listOf(
                LocationState.DENIED to MessageItem(RecordWords.NEEDS_LOCATION, MessageAction.OPEN_SETTINGS),
                LocationState.SERVICES_OFF to MessageItem(RecordWords.W2_SERVICES_OFF),
                LocationState.RESTRICTED to MessageItem(RecordWords.W3_RESTRICTED),
            )
            for ((state, expected) in cases) {
                rig.location.current = state
                rig.posted.value = emptyList()
                rig.screen.tapRecord()
                settle()
                assertFalse(rig.screen.state.value.isRecording, "$state: nothing starts")
                assertNull(rig.holder.recordingTrackId.value, "$state: the holder records nothing")
                assertEquals(listOf(expected), rig.posted.value, "$state: the bar's words and button")
            }
            assertEquals(RecordWords.W1_SETTINGS, MessageItem(RecordWords.NEEDS_LOCATION, MessageAction.OPEN_SETTINGS).buttonLabel)
            rig.location.current = LocationState.NOT_DETERMINED
            rig.location.answerToWhenInUse = LocationState.DENIED
            rig.posted.value = emptyList()
            rig.screen.tapRecord()
            settle()
            assertFalse(rig.screen.state.value.isRecording, "Don't Allow: nothing starts")
            assertEquals(listOf(RecordWords.NEEDS_LOCATION), rig.texts())
            rig.screen.onMessageAction(MessageAction.OPEN_SETTINGS)
            assertEquals(listOf("app"), rig.settings.opened, "W1 opens Forager's page in Settings")
        } finally {
            rig.close()
        }
    }

    /** Test 5: Precise Location off: the one-time prompt with P's key; granted starts, declined says W4 and starts nothing. */
    @Test
    fun reducedAccuracyAsksForPreciseOnceThenStartsOrSaysW4() = runTest {
        val rig = RecordScreenRig("precise").apply { open() }
        try {
            rig.location.current = LocationState.ALLOWED_REDUCED
            rig.location.grantsPrecise = false
            rig.screen.tapRecord()
            settle()
            assertEquals(listOf("precise:${RecordWords.PRECISE_PURPOSE_KEY}"), rig.location.asked)
            assertFalse(rig.screen.state.value.isRecording, "declined: nothing starts")
            assertEquals(listOf(MessageItem(RecordWords.W4_PRECISE_DECLINED, MessageAction.OPEN_SETTINGS)), rig.posted.value)

            rig.location.grantsPrecise = true
            rig.screen.tapRecord()
            waitFor("recording once precise is granted") { rig.screen.state.value.isRecording }
        } finally {
            rig.close()
        }
    }

    /** Test 6: location lost mid-recording: the holder stops it, and the bar says Android's words with W1, staying. */
    @Test
    fun locationLostDuringARecordingIsToldAndStays() = runTest {
        val rig = RecordScreenRig("lost").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            rig.posted.value = emptyList()
            rig.deny()
            waitFor("stopped") { !rig.screen.state.value.isRecording }
            waitFor("told") { rig.posted.value.isNotEmpty() }
            assertEquals(listOf(MessageItem(RecordWords.LOCATION_LOST, MessageAction.OPEN_SETTINGS, staysUntilDismissed = true)), rig.posted.value)
        } finally {
            rig.close()
        }
    }

    /** Test 7: W5 when the sweep ended a track an earlier process left open; nothing when it ended none. */
    @Test
    fun w5IsToldOnLaunchOnlyWhenATrackWasLeftOpen() = runTest {
        val none = RecordScreenRig("w5-none").apply { open() }
        try {
            settle()
            assertEquals(emptyList(), none.texts(), "nothing left open: nothing said")
        } finally {
            none.close()
        }
        val left = RecordScreenRig("w5-left").apply { abandonedEnded = listOf("left-by-a-killed-process") }
        left.open()
        try {
            waitFor("W5") { left.posted.value.isNotEmpty() }
            assertEquals(listOf(MessageItem(RecordWords.W5_CLOSED_DURING_RECORDING, staysUntilDismissed = true)), left.posted.value)
        } finally {
            left.close()
        }
    }

    /** Test 8: W6 at the first recording on this iPhone only, across recordings and a new controller (a relaunch). */
    @Test
    fun w6IsToldOnceOnly() = runTest {
        val rig = RecordScreenRig("w6").apply { open() }
        try {
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            assertEquals(listOf(RecordWords.W6_SILENCED_OR_FOCUS), rig.texts())
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("stopped") { !rig.screen.state.value.isRecording }
            rig.screen.tapRecord()
            waitFor("recording again") { rig.screen.state.value.isRecording }
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("stopped again") { !rig.screen.state.value.isRecording }
            val relaunched = rig.newScreen(rig.flags).also { it.start() }
            relaunched.tapRecord()
            waitFor("recording after a relaunch") { relaunched.state.value.isRecording }
            println("RECORD-SCREEN ${platform()} W6: posted=${rig.texts().size}")
            assertEquals(listOf(RecordWords.W6_SILENCED_OR_FOCUS), rig.texts(), "W6 once, never again")
        } finally {
            rig.close()
        }
    }

    /** Test 9: W7 at each recording's start while notifications are off, with its button; nothing while allowed. */
    @Test
    fun w7IsToldAtEachStartWhileNotificationsAreOff() = runTest {
        val rig = RecordScreenRig("w7").apply { open() }
        try {
            rig.flags.set(RecordScreenController.W6_SHOWN)
            rig.notifications.current = NotificationState.OFF
            repeat(2) {
                rig.screen.tapRecord()
                waitFor("recording") { rig.screen.state.value.isRecording }
                rig.screen.tapRecord()
                rig.screen.confirmStop()
                waitFor("stopped") { !rig.screen.state.value.isRecording }
            }
            val w7 = MessageItem(RecordWords.W7_NOTIFICATIONS_OFF, MessageAction.OPEN_NOTIFICATION_SETTINGS)
            assertEquals(listOf(w7, w7), rig.posted.value)
            rig.screen.onMessageAction(MessageAction.OPEN_NOTIFICATION_SETTINGS)
            assertEquals(listOf("notifications"), rig.settings.opened)

            rig.posted.value = emptyList()
            rig.notifications.current = NotificationState.ALLOWED
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            settle()
            assertEquals(emptyList(), rig.posted.value, "notifications allowed: no W7")
        } finally {
            rig.close()
        }
    }

    /** Test 10: the notification prompt at the first Record, while not asked; never again once answered. */
    @Test
    fun theNotificationPromptComesAtTheFirstRecordOnly() = runTest {
        val rig = RecordScreenRig("notify-prompt").apply { open() }
        try {
            rig.notifications.current = NotificationState.NOT_DETERMINED
            rig.notifications.answer = NotificationState.OFF
            rig.screen.tapRecord()
            waitFor("recording") { rig.screen.state.value.isRecording }
            assertEquals(1, rig.notifications.requests, "asked at the first Record")
            assertTrue(RecordWords.W7_NOTIFICATIONS_OFF in rig.texts(), "answered off: W7 at once")
            rig.screen.tapRecord()
            rig.screen.confirmStop()
            waitFor("stopped") { !rig.screen.state.value.isRecording }
            rig.screen.tapRecord()
            waitFor("recording again") { rig.screen.state.value.isRecording }
            assertEquals(1, rig.notifications.requests, "not asked again")
        } finally {
            rig.close()
        }
    }

    /**
     * -305 answer 4 (the owner's word), the order asserted: the first Record's notification prompt is requested right after
     * the recording has started (K's watches already carry the track) and not awaited, so the recording runs while it is
     * unanswered; W6 and W7 come after the answer.
     */
    @Test
    fun theFirstRecordsPromptIsRequestedRightAfterTheRecordingStartsAndIsNotAwaited() = runTest {
        val rig = RecordScreenRig("prompt-order").apply { open() }
        try {
            val answered = CompletableDeferred<Unit>()
            var recordingWhenAsked: String? = null
            var holderWhenAsked: String? = null
            rig.notifications.current = NotificationState.NOT_DETERMINED
            rig.notifications.answer = NotificationState.OFF
            rig.notifications.answered = answered
            rig.notifications.onAsked = {
                recordingWhenAsked = rig.alerts.watches.recordingTrack.value
                holderWhenAsked = rig.holder.recordingTrackId.value
            }
            // The tap's own coroutine waits for the answer before W6 and W7; the test runs it apart, as the screen's scope does.
            val tap = CoroutineScope(Dispatchers.Default).launch { rig.screen.tapRecord() }
            waitFor("the prompt requested") { rig.notifications.requests == 1 }
            println("RECORD-SCREEN ${platform()} prompt order: watches' track when asked=$recordingWhenAsked, holder's=$holderWhenAsked")
            assertNotNull(recordingWhenAsked, "requested after the recording started: the watches carry its track")
            assertEquals(recordingWhenAsked, holderWhenAsked, "the same recording, already started")
            assertTrue(rig.screen.state.value.isRecording || rig.holder.recordingTrackId.value != null, "the recording runs while the prompt is unanswered")
            assertEquals(emptyList(), rig.texts(), "W6 and W7 wait for the answer")
            answered.complete(Unit)
            tap.join()
            waitFor("W7 after the answer") { RecordWords.W7_NOTIFICATIONS_OFF in rig.texts() }
            assertEquals(1, rig.notifications.requests, "asked once")
        } finally {
            rig.close()
        }
    }

    /** Lets the controller's launched work run; used only where the assertion is that something did not happen. */
    private suspend fun settle() = withContext(Dispatchers.Default) { delay(300L) }
}
