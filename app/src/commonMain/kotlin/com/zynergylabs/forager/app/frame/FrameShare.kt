package com.zynergylabs.forager.app.frame

/** What the system's share sheet reported (part 2's pre-build 1.5). */
enum class FrameShareResult { SHARED, CANCELLED, FAILED }

/** Sharing a file through the system's share sheet (-338: "sharing through the system share sheet"). Main thread only. */
interface FrameShare {
    /** Shows the share sheet for the file at [path]; [onFinished] is called once, with what happened. */
    fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit)
}

/** For a holder with nowhere to share from: every share fails, said so, never a silent nothing. */
object NoFrameShare : FrameShare {
    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) = onFinished(FrameShareResult.FAILED)
}
