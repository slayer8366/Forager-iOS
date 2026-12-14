package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlinx.coroutines.CancellationException
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/**
 * The Journal's guard around the frame's share seam (F3, RECORD -374). The seam answers when the share sheet is done; but
 * UIKit's presentViewController can decline without a word (a presentation already under way, a view not in the window), and
 * then no answer ever comes, so the Journal's one-share flag stayed set for the process (Share dead) and the file stayed until
 * the next sweep. Here the seam's answer is passed on once; if the seam throws, or returns with no share sheet up and no
 * answer given, FAILED is answered instead (the Journal then removes the file and says sharing could not open). A late
 * answer after that is dropped. Wraps the frame's seam from outside; the frame's own code is unchanged.
 */
/** How long after the seam returns the guard looks for the share sheet (a seam only for now; not yet used). */
const val SHARE_SHEET_CHECK_MILLIS = 10_000L

class JournalShareGuard(
    private val inner: FrameShare,
    private val isSheetUp: () -> Boolean = ::shareSheetIsUp,
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
    /** Runs a check after a delay (milliseconds). A seam only for now: the check still runs at once. */
    private val later: (delayMillis: Long, check: () -> Unit) -> Unit = { _, check -> check() },
) : FrameShare {
    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
        var answered = false
        val once = { result: FrameShareResult ->
            if (answered) {
                log("A late share answer ($result) for '$path' after the guard answered was dropped")
            } else {
                answered = true
                onFinished(result)
            }
        }
        try {
            inner.shareFile(path, once)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            log("The share seam threw for '$path': $e")
            once(FrameShareResult.FAILED)
            return
        }
        if (!answered && !isSheetUp()) {
            log("No share sheet came up for '$path'; taken as failed")
            once(FrameShareResult.FAILED)
        }
    }
}

/** Whether a share sheet is presented anywhere above the key window's root (presentViewController sets it at once). */
@Suppress("DEPRECATION")
fun shareSheetIsUp(): Boolean {
    var vc: UIViewController? = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (vc != null) {
        if (vc is UIActivityViewController) return true
        vc = vc.presentedViewController
    }
    return false
}
