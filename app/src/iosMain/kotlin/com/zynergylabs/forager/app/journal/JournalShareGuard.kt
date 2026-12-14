package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlinx.coroutines.CancellationException
import platform.UIKit.UIActivityViewController
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/**
 * How long after the frame's seam returns the guard looks once for the share sheet. The owner's choice, 2026-12-13,
 * verbatim: "Wait 10 s, then check (Recommended)" (rejected: "As Android: no check"; RECORD -385). Why later and not at
 * once: in app 49213380874 the presenter (the SwiftUI hosting root, in the key window, nothing presented, not in a
 * transition) had presented nothing when presentViewController returned, and the sheet's completion ran some seconds after;
 * a check at once answered FAILED, removed the file and dropped the sheet's own answer. A check too early breaks a working
 * share; one too late only keeps Share waiting for the bound in a case seen once (app 49204440183).
 */
const val SHARE_SHEET_CHECK_MILLIS = 10_000L

/**
 * The Journal's guard around the frame's share seam (F3, RECORD -374). The seam answers when the share sheet is done; but
 * UIKit's presentViewController can decline without a word (a presentation already under way, a view not in the window), and
 * then no answer ever comes, so the Journal's one-share flag stayed set for the process (Share dead) and the file stayed until
 * the next sweep. Here:
 * - the seam's answer is passed on once, whenever it comes before the guard has answered;
 * - a seam that throws is answered FAILED at once;
 * - otherwise one check runs on the main queue [SHARE_SHEET_CHECK_MILLIS] after the seam returns: if no answer has come by
 *   then and no share sheet is up, FAILED is answered (the Journal then removes the file and says sharing could not open);
 *   a sheet that is up by then, however late it came, is left to answer itself;
 * - after the guard has answered FAILED, a late answer from the sheet is dropped (logged): the file is gone by then.
 * Android has no such check: its chooser is fire-and-forget (Forager `TrackExportPanel.kt:282`, `TrackGpxExporter.kt:74-79`).
 * Wraps the frame's seam from outside; the frame's own code is unchanged.
 */
class JournalShareGuard(
    private val inner: FrameShare,
    /** Where the Journal's shared files are removed (IosSharedFiles in the app). */
    private val files: SharedFileRemover,
    /**
     * Taken just before the seam is called: returns the check made at [SHARE_SHEET_CHECK_MILLIS], whether a sheet is still up.
     * A seam only for now: the check is still the old one, a share sheet anywhere in the key window's chain.
     */
    private val watch: () -> () -> Boolean = { ::shareSheetIsUp },
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
    /** Runs the one check after a delay in milliseconds: the main queue in the app, by hand in tests. */
    private val later: (delayMillis: Long, check: () -> Unit) -> Unit = ::onMainQueueAfter,
) : FrameShare {
    /** The frame's seam this guard wraps, for the wiring test. */
    internal val wrapped: FrameShare get() = inner

    /** The remover the Journal is given with this guard. A seam only for now: it removes as [files] does. */
    val remover: SharedFileRemover = SharedFileRemover { files.remove(it) }

    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
        val isSheetUp = watch()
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
        if (answered) return
        later(SHARE_SHEET_CHECK_MILLIS) {
            if (!answered && !isSheetUp()) {
                log("No share sheet up ${SHARE_SHEET_CHECK_MILLIS} ms after the seam for '$path'; taken as failed")
                once(FrameShareResult.FAILED)
            }
        }
    }
}

/** Runs [check] on the main queue after [delayMillis]. */
private fun onMainQueueAfter(delayMillis: Long, check: () -> Unit) {
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW, delayMillis * NSEC_PER_MSEC.toLong()), dispatch_get_main_queue(), check)
}

/** Whether what a presenter presents counts as a sheet still up. A seam only for now: a share sheet only. */
internal fun countsAsUp(presented: UIViewController?): Boolean = presented is UIActivityViewController

/** Whether a share sheet is presented anywhere above the key window's root (not set at once by every presenter: app 49213380874). */
@Suppress("DEPRECATION")
fun shareSheetIsUp(): Boolean {
    var vc: UIViewController? = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (vc != null) {
        if (vc is UIActivityViewController) return true
        vc = vc.presentedViewController
    }
    return false
}
