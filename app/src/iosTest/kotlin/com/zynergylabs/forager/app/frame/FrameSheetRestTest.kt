package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Where a two-height sheet's drag ends (pre-build 1.4; -338 Q5 "Two heights, iPhone rule"): the nearer rest, or the next
 * rest in a flick's direction; down from half past the close distance, or a flick down from half, closes it (null).
 * Offsets: 0 is full, [gap] is half; [drag] is how far down the finger moved (negative: up).
 */
class FrameSheetRestTest {
    private val gap = 400f
    private val close = 80f
    private val flick = 700f

    private fun end(from: FrameSheetRest, drag: Float, speed: Float = 0f) =
        sheetRestAfterDrag(from, dragDownPx = drag, downPerSecond = speed, halfGapPx = gap, closePx = close, flickPx = flick)

    @Test
    fun aShortDragStaysAtItsRest() {
        assertEquals(FrameSheetRest.HALF, end(FrameSheetRest.HALF, 60f))
        assertEquals(FrameSheetRest.FULL, end(FrameSheetRest.FULL, 150f))
        assertEquals(FrameSheetRest.HALF, end(FrameSheetRest.HALF, -150f))
    }

    @Test
    fun aDragPastHalfTheGapGoesToTheOtherRest() {
        assertEquals(FrameSheetRest.FULL, end(FrameSheetRest.HALF, -250f))
        assertEquals(FrameSheetRest.HALF, end(FrameSheetRest.FULL, 250f))
    }

    @Test
    fun downFromHalfPastTheCloseDistanceCloses() {
        assertNull(end(FrameSheetRest.HALF, close + 1f))
        assertNull(end(FrameSheetRest.FULL, gap + close + 1f))
    }

    @Test
    fun aFlickGoesOneRestInItsDirection() {
        assertEquals(FrameSheetRest.FULL, end(FrameSheetRest.HALF, -20f, speed = -900f))
        assertEquals(FrameSheetRest.HALF, end(FrameSheetRest.FULL, 20f, speed = 900f))
        assertNull(end(FrameSheetRest.HALF, 20f, speed = 900f))
        assertEquals(FrameSheetRest.FULL, end(FrameSheetRest.FULL, -20f, speed = -900f))
    }

    @Test
    fun aSlowDragIsJudgedByWhereItEnds() {
        assertEquals(FrameSheetRest.HALF, end(FrameSheetRest.HALF, 20f, speed = 300f))
    }
}
