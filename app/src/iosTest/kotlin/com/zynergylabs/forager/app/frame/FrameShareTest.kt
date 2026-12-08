package com.zynergylabs.forager.app.frame

import platform.Foundation.NSURL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The share seam (pre-build 1.5), without showing anything: the one item is the file's URL; the system's answer maps to
 * the result, once; a missing file or nothing to present from is FAILED, never a silent nothing.
 */
class FrameShareTest {
    private class Presenter(var ok: Boolean = true) {
        var items: List<Any?>? = null
        var finish: ((completed: Boolean, error: Boolean) -> Unit)? = null
        fun present(items: List<Any?>, done: (Boolean, Boolean) -> Unit): Boolean {
            this.items = items
            finish = done
            return ok
        }
    }

    private fun share(presenter: Presenter, exists: Boolean = true) =
        IosFrameShare(fileExists = { exists }, present = presenter::present)

    @Test
    fun theOneItemIsTheFilesUrl() {
        val p = Presenter()
        share(p).shareFile("/tmp/frame-share-test.gpx") {}
        val item = p.items?.single()
        assertTrue(item is NSURL, "the item is not an NSURL: $item")
        assertEquals("/tmp/frame-share-test.gpx", (item as NSURL).path)
        assertTrue(item.isFileURL())
    }

    @Test
    fun theSystemsAnswerMapsToTheResultOnce() {
        for ((answer, want) in listOf(Pair(true to false, FrameShareResult.SHARED), Pair(false to false, FrameShareResult.CANCELLED), Pair(false to true, FrameShareResult.FAILED))) {
            val p = Presenter()
            val got = mutableListOf<FrameShareResult>()
            share(p).shareFile("/tmp/x.gpx") { got += it }
            p.finish!!(answer.first, answer.second)
            p.finish!!(answer.first, answer.second)
            assertEquals(listOf(want), got, "answer $answer")
        }
    }

    @Test
    fun aMissingFileFailsWithoutPresenting() {
        val p = Presenter()
        val got = mutableListOf<FrameShareResult>()
        share(p, exists = false).shareFile("/tmp/none.gpx") { got += it }
        assertEquals(listOf(FrameShareResult.FAILED), got)
        assertFalse(p.items != null, "it presented for a missing file")
    }

    @Test
    fun nothingToPresentFromFails() {
        val p = Presenter(ok = false)
        val got = mutableListOf<FrameShareResult>()
        share(p).shareFile("/tmp/x.gpx") { got += it }
        assertEquals(listOf(FrameShareResult.FAILED), got)
    }
}
