package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * F3 (RECORD -374): the Journal's guard around the frame's share seam. The seam answers once the share sheet is done, but
 * UIKit's presentViewController can decline silently (a presentation already in progress, a view out of the window), and a
 * seam can throw; either left the Journal's one-share flag set for the process and Share dead. The guard answers FAILED, once,
 * when the seam throws or when no share sheet is up after the seam returns; a sheet that is up is left to answer itself.
 */
class JournalShareGuardTest {
    private class Seam(val behaviour: (onFinished: (FrameShareResult) -> Unit) -> Unit) : FrameShare {
        override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = behaviour(onFinished)
    }

    @Test
    fun aSheetThatWasNeverPresentedIsAnsweredFailedOnce() {
        val answers = mutableListOf<FrameShareResult>()
        var late: ((FrameShareResult) -> Unit)? = null
        JournalShareGuard(Seam { late = it }, isSheetUp = { false }, log = {}).shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(listOf(FrameShareResult.FAILED), answers, "a sheet never presented was not answered")
        late?.invoke(FrameShareResult.CANCELLED)
        assertEquals(listOf(FrameShareResult.FAILED), answers, "answered twice")
    }

    @Test
    fun aSeamThatThrowsIsAnsweredFailed() {
        val answers = mutableListOf<FrameShareResult>()
        JournalShareGuard(Seam { error("thrown") }, isSheetUp = { false }, log = {}).shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(listOf(FrameShareResult.FAILED), answers)
    }

    @Test
    fun aSheetThatIsUpIsLeftToAnswerItself() {
        val answers = mutableListOf<FrameShareResult>()
        var later: ((FrameShareResult) -> Unit)? = null
        JournalShareGuard(Seam { later = it }, isSheetUp = { true }, log = {}).shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(emptyList(), answers, "a sheet on screen was answered before it was done")
        later?.invoke(FrameShareResult.SHARED)
        assertEquals(listOf(FrameShareResult.SHARED), answers)
    }

    @Test
    fun aSeamThatAnswersAtOnceIsPassedThroughOnce() {
        val answers = mutableListOf<FrameShareResult>()
        JournalShareGuard(Seam { it(FrameShareResult.FAILED) }, isSheetUp = { false }, log = {}).shareFile("/tmp/x.gpx") { answers += it }
        assertEquals(listOf(FrameShareResult.FAILED), answers)
    }
}
