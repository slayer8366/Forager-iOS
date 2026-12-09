package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.frame.FrameMessages
import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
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

    @Test
    fun resigningAndGoingToTheBackgroundWriteNothingAndUndoWorksOnReturn() = runTest {
        val deleted = mutableListOf<String>()
        val messages = FrameMessages()
        val state = JournalState(
            source = JournalTrackSource { Result.success(listOf(Track("a", null, 1L, 2L, emptyList()), Track("b", null, 3L, 4L, emptyList()))) },
            actions = JournalActions(delete = TrackDelete { id -> deleted += id; Result.success(Unit) }),
            messages = messages,
            share = object : FrameShare {
                override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.CANCELLED)
            },
            remover = SharedFileRemover { },
            prompt = null,
            texts = Texts,
            scope = this,
            log = {},
        )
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
