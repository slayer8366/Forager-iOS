package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import platform.UIKit.UIViewController
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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

    /** The files the guard removes itself (a late answer after the check's FAILED), in order. */
    private class Files : SharedFileRemover {
        val removed = mutableListOf<String>()
        override fun remove(path: String) { removed += path }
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
        JournalShareGuard(Seam { late = it }, files = Files(), watch = { { false } }, log = {}, later = clock.later)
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
        JournalShareGuard(Seam { later = it }, files = Files(), watch = { { up } }, log = {}, later = clock.later)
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
        JournalShareGuard(Seam { later = it }, files = Files(), watch = { { false } }, log = {}, later = clock.later)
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
        JournalShareGuard(Seam { error("thrown") }, files = Files(), watch = { { false } }, log = {}, later = clock.later)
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
        JournalShareGuard(Seam { later = it }, files = Files(), watch = { { true } }, log = {}, later = clock.later)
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
        JournalShareGuard(Seam { it(FrameShareResult.FAILED) }, files = Files(), watch = { { false } }, log = {}, later = clock.later)
            .shareFile("/tmp/x.gpx") { answers += it }
        clock.runAll()
        assertEquals(listOf(FrameShareResult.FAILED), answers)
    }

    // The owner, 2026-12-14: "Keep it, as Android (Recommended)" (rejected: "Remove at once, as now"). After the check's
    // FAILED the file is kept for a sheet that may still come up; the sheet's late answer removes it, as an ordinary answer
    // would; otherwise the hourly sweep does. The answer is still not passed on twice.
    @Test
    fun aFileIsKeptAfterTheChecksFailedAndTheSheetsLateAnswerRemovesIt() {
        val answers = mutableListOf<FrameShareResult>()
        val clock = Manual()
        val files = Files()
        var late: ((FrameShareResult) -> Unit)? = null
        val guard = JournalShareGuard(Seam { late = it }, files = files, watch = { { false } }, log = {}, later = clock.later)
        guard.shareFile("/tmp/kept.gpx") { result ->
            answers += result
            guard.remover.remove("/tmp/kept.gpx") // as the Journal does on every answer
        }
        clock.runAll()
        assertEquals(listOf(FrameShareResult.FAILED), answers)
        assertEquals(emptyList(), files.removed, "the file was removed after the check's FAILED")
        late?.invoke(FrameShareResult.CANCELLED)
        assertEquals(listOf(FrameShareResult.FAILED), answers, "the late answer was passed on")
        assertEquals(listOf("/tmp/kept.gpx"), files.removed, "the sheet's late answer did not remove the kept file")
    }

    @Test
    fun aFileWithAnOrdinaryAnswerOrAThrowIsRemovedAtOnce() {
        val clock = Manual()
        val files = Files()
        val answering = JournalShareGuard(Seam { it(FrameShareResult.SHARED) }, files = files, watch = { { false } }, log = {}, later = clock.later)
        answering.shareFile("/tmp/a.gpx") { answering.remover.remove("/tmp/a.gpx") }
        val throwing = JournalShareGuard(Seam { error("thrown") }, files = files, watch = { { false } }, log = {}, later = clock.later)
        throwing.shareFile("/tmp/b.gpx") { throwing.remover.remove("/tmp/b.gpx") }
        clock.runAll()
        assertEquals(listOf("/tmp/a.gpx", "/tmp/b.gpx"), files.removed)
    }

    // The presenter is looked at just before the seam is called (the check is about what is presented over it since).
    @Test
    fun thePresenterIsTakenBeforeTheSeamIsCalled() {
        val order = mutableListOf<String>()
        val clock = Manual()
        JournalShareGuard(
            Seam { order += "seam" },
            files = Files(),
            watch = { order += "watch"; { order += "check"; true } },
            log = {},
            later = clock.later,
        ).shareFile("/tmp/x.gpx") {}
        clock.runAll()
        assertEquals(listOf("watch", "seam", "check"), order)
    }

    // S2 of the 2026-12-14 review: anything presented over the presenter since the seam counts as a sheet still up, not only
    // a share sheet, so an activity UIKit shows in place of the sheet (Mail, Messages, a custom activity) is not called
    // failed. A plain view controller stands for such an activity.
    @Test
    fun anyViewControllerPresentedOverThePresenterCountsAsUp() {
        assertTrue(countsAsUp(UIViewController()), "an activity presented in place of the share sheet was not counted as up")
        assertFalse(countsAsUp(null), "nothing presented was counted as up")
    }
}
