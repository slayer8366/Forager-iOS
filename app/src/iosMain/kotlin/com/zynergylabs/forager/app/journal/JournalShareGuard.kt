package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.frame.FrameShare
import com.zynergylabs.forager.app.frame.FrameShareResult
import kotlinx.coroutines.CancellationException
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time
import platform.UIKit.UIActivityViewController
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
 * then no answer ever comes, so the Journal's one-share flag stayed set for the process (Share dead). Here:
 * - the presenter is looked at just before the seam is called ([watch]): the top of the key window's presented chain, the
 *   view controller the frame's `presentFromTop` presents from;
 * - the seam's answer is passed on once, whenever it comes before the guard has answered;
 * - a seam that throws is answered FAILED at once, and its file removed at once;
 * - otherwise one check runs on the main queue [SHARE_SHEET_CHECK_MILLIS] after the seam returns. The rule (S2 of the
 *   2026-12-14 review): a sheet is still up when that presenter is presenting any view controller at the check, of any class
 *   ([countsAsUp]), so an activity UIKit shows in place of the share sheet (Mail, Messages) is not called failed. If no
 *   answer has come and nothing is presented over the presenter, FAILED is answered: the Journal says sharing could not open
 *   and Share works again;
 * - after the check's FAILED the file is kept (the owner, 2026-12-14, verbatim: "Keep it, as Android (Recommended)";
 *   rejected: "Remove at once, as now"): [remover] does not remove it then, since a sheet may still come up for it (S1); the
 *   sheet's late answer removes it, as an ordinary answer would, and is not passed on; otherwise the hourly sweep
 *   ([IosGpxFileWriter], as Android's `TrackGpxExporter.kt:73-81`) or the next launch's sweep does. Each share has a file of
 *   its own (a folder of its own), so a second Share never overwrites a kept file.
 * Android has no check: its chooser is fire-and-forget (Forager `TrackExportPanel.kt:282`). Wraps the frame's seam from
 * outside; the frame's own code is unchanged.
 */
class JournalShareGuard(
    private val inner: FrameShare,
    /** Where the Journal's shared files are removed (IosSharedFiles in the app). */
    private val files: SharedFileRemover,
    /** Taken just before the seam is called: returns the check made at [SHARE_SHEET_CHECK_MILLIS], whether a sheet is still up. */
    private val watch: () -> () -> Boolean = ::watchPresenter,
    private val log: (String) -> Unit = { println("JOURNAL: $it") },
    /** Runs the one check after a delay in milliseconds: the main queue in the app, by hand in tests. */
    private val later: (delayMillis: Long, check: () -> Unit) -> Unit = ::onMainQueueAfter,
) : FrameShare {
    /** The frame's seam this guard wraps, for the wiring test. */
    internal val wrapped: FrameShare get() = inner

    /** Files kept after the check's FAILED, until the sheet's late answer. Main thread only, as the seam. */
    private val kept = mutableSetOf<String>()

    /** The remover the Journal is given with this guard: as [files], except a file kept after the check's FAILED. */
    val remover: SharedFileRemover = SharedFileRemover { path ->
        // PLANT 1: the file removed at once after the check's FAILED.
        files.remove(path)
    }

    override fun shareFile(path: String, onFinished: (FrameShareResult) -> Unit) {
        val isSheetUp = watch()
        var answered = false
        val once = { result: FrameShareResult ->
            if (!answered) {
                answered = true
                onFinished(result)
            } else if (kept.remove(path)) {
                log("A late share answer ($result) for '$path' after the check's FAILED: not passed on; its kept file removed now")
                files.remove(path)
            } else {
                log("A late share answer ($result) for '$path' after the guard answered was dropped")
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
                log("Nothing presented over the presenter ${SHARE_SHEET_CHECK_MILLIS} ms after the seam for '$path'; taken as failed, the file kept")
                kept += path
                once(FrameShareResult.FAILED)
            }
        }
    }
}

/** Runs [check] on the main queue after [delayMillis]. */
private fun onMainQueueAfter(delayMillis: Long, check: () -> Unit) {
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW, delayMillis * NSEC_PER_MSEC.toLong()), dispatch_get_main_queue(), check)
}

/**
 * The presenter the frame's `presentFromTop` will use (the key window's root, down its presented chain), taken now; the
 * returned check says whether it is presenting anything then. Read once, before the seam: the check does not read the key
 * window again (N1 of the 2026-12-14 review).
 */
@Suppress("DEPRECATION")
fun watchPresenter(): () -> Boolean {
    var top: UIViewController? = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (true) top = top?.presentedViewController ?: break
    val presenter = top
    return { countsAsUp(presenter?.presentedViewController) }
}

/** S2: whatever the presenter presents counts as a sheet still up, of any class (the share sheet or an activity in its place). */
// PLANT 2: only a share sheet counted as up.
internal fun countsAsUp(presented: UIViewController?): Boolean = presented is UIActivityViewController
