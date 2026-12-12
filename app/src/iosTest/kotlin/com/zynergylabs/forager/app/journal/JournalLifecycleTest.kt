package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The owner's ruling on the review's S6, 2026-12-08: "As Android: keep it pending". A pending delete is written only when
 * its bar ends; resigning active and going to the background write nothing, and on return its Undo still brings the row
 * back. If iOS ends the app meanwhile the delete is lost and the track stays saved, as on Android (whose pending delete is
 * written only by `commitOnCleared`). Driven by posting the system's own notifications on the simulator.
 */
class JournalLifecycleTest {
    private object Texts : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
        override val unit = DistanceUnit.KILOMETERS
        override val decimalSeparator = '.'
    }

    /**
     * What the product does when a pending delete's time runs out while the app is in the background: the Journal has no
     * timer of its own; the bar's 10 s are the frame's (`FrameMessageBar`, a coroutine delay on the main thread), which runs
     * while the process runs and, if iOS suspends the app, resumes on return. When the bar's time ends, by its timer here, the
     * delete is written, once; on return the Undo is gone with its bar. Nothing is written by leaving or returning itself.
     */
    private fun state(messages: FrameMessages, deleted: MutableList<String>, scope: TestScope) = JournalState(
        source = JournalTrackSource {
            Result.success(listOf(Track("a", null, 1L, 2L, emptyList()), Track("b", null, 3L, 4L, emptyList())).filter { it.id !in deleted })
        },
        actions = JournalActions(delete = TrackDelete { id -> deleted += id; Result.success(Unit) }),
        messages = messages,
        share = object : FrameShare {
            override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.CANCELLED)
        },
        remover = SharedFileRemover { },
        prompt = null,
        texts = Texts,
        scope = scope,
        log = {},
    )

    @Test
    fun aDeletesTimeEndingWhileAwayWritesItOnceAndUndoIsGoneOnReturn() = runTest {
        val deleted = mutableListOf<String>()
        val messages = FrameMessages()
        val state = state(messages, deleted, this)
        state.load(); advanceUntilIdle()
        state.delete("a")
        val centre = NSNotificationCenter.defaultCenter
        centre.postNotificationName(UIApplicationWillResignActiveNotification, null)
        centre.postNotificationName(UIApplicationDidEnterBackgroundNotification, null)
        advanceUntilIdle()
        assertTrue(deleted.isEmpty())
        messages.current?.let { messages.expire(it) } // the bar's own time ending while the app is away
        advanceUntilIdle()
        assertEquals(listOf("a"), deleted)
        centre.postNotificationName(UIApplicationWillEnterForegroundNotification, null)
        centre.postNotificationName(UIApplicationDidBecomeActiveNotification, null)
        advanceUntilIdle()
        assertEquals(null, messages.current, "an Undo bar is still offered for a written delete")
        assertEquals(listOf("b"), state.shown?.map { it.id })
        assertEquals(listOf("a"), deleted, "written more than once")
    }

    @Test
    fun resigningAndGoingToTheBackgroundWriteNothingAndUndoWorksOnReturn() = runTest {
        val deleted = mutableListOf<String>()
        val messages = FrameMessages()
        val state = state(messages, deleted, this)
        state.load(); advanceUntilIdle()
        state.delete("a")
        val centre = NSNotificationCenter.defaultCenter
        listOf(UIApplicationWillResignActiveNotification, UIApplicationDidEnterBackgroundNotification).forEach {
            centre.postNotificationName(it, null)
        }
        advanceUntilIdle()
        assertTrue(deleted.isEmpty(), "leaving the app wrote the pending delete")
        listOf(UIApplicationWillEnterForegroundNotification, UIApplicationDidBecomeActiveNotification).forEach {
            centre.postNotificationName(it, null)
        }
        advanceUntilIdle()
        assertEquals("Track deleted", messages.current?.message?.text, "the Undo bar is gone on return")
        assertEquals(listOf("b"), state.shown?.map { it.id })
        messages.performAction()
        advanceUntilIdle()
        assertEquals(listOf("b", "a"), state.shown?.map { it.id }, "Undo after return did not bring the row back")
        assertTrue(deleted.isEmpty())
    }
}
