package com.zynergylabs.forager.app.night

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/**
 * The review's S2, the retry: Night Mode's style is tried on the windows each frame until one takes it, and if none has
 * within the frames allowed it logs once rather than giving up silently.
 */
class NightWindowsTest {
    private val logged = mutableListOf<String>()

    /** A fake set of windows that appear after [appearAfter] tries; counts tries and frames waited. */
    private class Windows(private val appearAfter: Int, private val count: Int = 1) {
        var tries = 0
        var frames = 0
        fun apply(@Suppress("UNUSED_PARAMETER") mode: AppThemeMode): Int = if (tries++ >= appearAfter) count else 0
    }

    @Test
    fun aWindowThereAtOnceTakesItAtTheFirstTryWithNoLog() = runTest {
        val w = Windows(appearAfter = 0, count = 2)
        val took = applyToWindowsWithin(AppThemeMode.DARK, w::apply, 60, { w.frames++ }) { logged += it }
        assertEquals(2, took)
        assertEquals(1, w.tries)
        assertEquals(0, w.frames)
        assertEquals(emptyList(), logged)
    }

    @Test
    fun aWindowThatAppearsAfterSomeFramesTakesItThen() = runTest {
        val w = Windows(appearAfter = 5)
        val took = applyToWindowsWithin(AppThemeMode.LIGHT, w::apply, 60, { w.frames++ }) { logged += it }
        assertEquals(1, took)
        assertEquals(6, w.tries, "tried each frame until the window was there")
        assertEquals(5, w.frames)
        assertEquals(emptyList(), logged)
    }

    @Test
    fun noWindowWithinTheFramesIsLoggedOnce() = runTest {
        val w = Windows(appearAfter = Int.MAX_VALUE)
        val took = applyToWindowsWithin(AppThemeMode.DARK, w::apply, 60, { w.frames++ }) { logged += it }
        assertEquals(0, took)
        assertEquals(61, w.tries, "the first try and one after each of the 60 frames")
        assertEquals(60, w.frames)
        assertEquals(1, logged.size, "logged: $logged")
        assertEquals(true, logged.single().contains("DARK"), "the log names the mode: $logged")
    }
}
