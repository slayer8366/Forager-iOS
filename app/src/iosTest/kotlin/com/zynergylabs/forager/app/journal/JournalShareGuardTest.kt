package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * F3 (RECORD -374): the Journal's guard around the frame's share seam. The seam answers once the share sheet is done, but
 * UIKit's presentViewController can decline silently (a presentation already in progress, a view out of the window), and a
 * seam can throw; either left the Journal's one-share flag set for the process and Share dead. The guard answers FAILED, once,
 * when the seam throws at once, or when no answer has come and no share sheet is up when its one later check runs; a sheet
 * that is up, or comes up late (app 49213380874: the presentation completed after the seam returned), answers itself.
 */
class JournalShareGuardTest {
    private class Seam(val behaviour: (onFinished: (FrameShareResult) -> Unit) -> Unit) : FrameShare {
        override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = behaviour(onFinished)
    }

    /** A scheduler the test runs by hand: the checks the guard asked for, with their delays. */
    private class Manual {
        val delays = mutableListOf<Long>()
        private val checks = mutableListOf<() -> Unit>()
        val later: (Long, () -> Unit) -> Unit = { delay, check -> delays += delay; checks += check }
        fun runAll() {
            val due = checks.toList()
            checks.clear()
            due.forEach { it() }
        }
    }

    @Test
    fun aSheetThatWasNeverPresentedIsAnsweredFailedOnce() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        var late: ((FrameShareResult) -> Unit)? = null
        JournalShareGuard(Seam { late = it }, isSheetUp = { false }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(emptyList(), answers, "answered before the check ran")
        assertEquals(listOf(SHARE_SHEET_CHECK_MILLIS), clock.delays, "not one check at the bound")
        clock.runAll()
        assertEquals(listOf(FrameShareResult.FAILED), answers, "a sheet never presented was not answered once the check ran")
        late?.invoke(FrameShareResult.CANCELLED)
        assertEquals(listOf(FrameShareResult.FAILED), answers, "answered twice")
    }

    @Test
    fun aSheetThatComesUpLateIsLeftToAnswerItself() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        var up = false
        var later: ((FrameShareResult) -> Unit)? = null
        JournalShareGuard(Seam { later = it }, isSheetUp = { up }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(emptyList(), answers, "a sheet still coming up was answered at once")
        up = true
        clock.runAll()
        assertEquals(emptyList(), answers, "a sheet up by the check was answered")
        later?.invoke(FrameShareResult.CANCELLED)
        assertEquals(listOf(FrameShareResult.CANCELLED), answers, "the sheet's own answer did not pass through")
    }

    @Test
    fun anAnswerAfterTheSeamReturnsAndBeforeTheCheckPassesThroughAndTheCheckDoesNothing() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        var later: ((FrameShareResult) -> Unit)? = null
        JournalShareGuard(Seam { later = it }, isSheetUp = { false }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        later?.invoke(FrameShareResult.CANCELLED)
        assertEquals(listOf(FrameShareResult.CANCELLED), answers, "the sheet's answer before the check did not pass through")
        clock.runAll()
        assertEquals(listOf(FrameShareResult.CANCELLED), answers, "the check answered after the sheet had")
    }

    @Test
    fun aSeamThatThrowsIsAnsweredFailed() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        JournalShareGuard(Seam { error("thrown") }, isSheetUp = { false }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(listOf(FrameShareResult.FAILED), answers)
        clock.runAll()
        assertEquals(listOf(FrameShareResult.FAILED), answers, "answered twice")
    }

    @Test
    fun aSheetThatIsUpIsLeftToAnswerItself() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        var later: ((FrameShareResult) -> Unit)? = null
        JournalShareGuard(Seam { later = it }, isSheetUp = { true }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        clock.runAll()
        assertEquals(emptyList(), answers, "a sheet on screen was answered before it was done")
        later?.invoke(FrameShareResult.SHARED)
        assertEquals(listOf(FrameShareResult.SHARED), answers)
    }

    @Test
    fun aSeamThatAnswersAtOnceIsPassedThroughOnce() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        JournalShareGuard(Seam { it(FrameShareResult.FAILED) }, isSheetUp = { false }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        clock.runAll()
        assertEquals(listOf(FrameShareResult.FAILED), answers)
    }
}
