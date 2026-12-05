package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The message bar's queue (pre-build section 5): one at a time, in posting order, as Material's host. */
class FrameMessagesTest {
    @Test
    fun messagesShowOneAtATimeInOrder() {
        val messages = FrameMessages()
        val a = messages.post(FrameMessage("a"))
        messages.post(FrameMessage("b"))
        assertEquals("a", messages.current?.message?.text)
        a.dismiss()
        assertEquals("b", messages.current?.message?.text)
    }

    @Test
    fun dismissingAWaitingMessageDropsItWithoutShowingIt() {
        val messages = FrameMessages()
        messages.post(FrameMessage("a"))
        val b = messages.post(FrameMessage("b"))
        messages.post(FrameMessage("c"))
        b.dismiss()
        messages.current!!.handle.dismiss()
        assertEquals("c", messages.current?.message?.text)
    }

    @Test
    fun theActionRunsOnceAndDismisses() {
        val messages = FrameMessages()
        var ran = 0
        messages.post(FrameMessage("a", actionLabel = "Settings", onAction = { ran++ }))
        messages.performAction()
        messages.performAction()
        assertEquals(1, ran)
        assertNull(messages.current)
    }

    @Test
    fun anExpiryOfAMessageNoLongerShownChangesNothing() {
        val messages = FrameMessages()
        val a = messages.post(FrameMessage("a"))
        val shownA = messages.current!!
        messages.post(FrameMessage("b"))
        a.dismiss()
        messages.expire(shownA)
        assertEquals("b", messages.current?.message?.text)
    }

    @Test
    fun durationsAreMaterials() {
        assertEquals(4_000L, FrameMessageDuration.SHORT.millis)
        assertEquals(10_000L, FrameMessageDuration.LONG.millis)
        assertNull(FrameMessageDuration.UNTIL_DISMISSED.millis)
    }
}
