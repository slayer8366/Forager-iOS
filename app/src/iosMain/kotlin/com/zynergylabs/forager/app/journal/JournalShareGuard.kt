package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult

/**
 * The Journal's guard around the frame's share seam (F3, RECORD -374). The seam only.
 */
class JournalShareGuard(
    private val inner: FrameShare,
    private val isSheetUp: () -> Boolean,
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
) : FrameShare {
    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = inner.shareFile(path, onFinished)
}
