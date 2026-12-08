package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What a sheet's content may do: close itself, and move a two-height sheet between its rests. */
interface FrameSheetScope {
    fun dismiss()

    /** A two-height sheet to its full rest; nothing for a [FrameSheetHeights.FIT] sheet. */
    fun expand() {}

    /** A two-height sheet to its half rest; nothing for a [FrameSheetHeights.FIT] sheet. */
    fun collapse() {}
}

/** How tall a sheet is (part 2's pre-build 1.4). */
enum class FrameSheetHeights {
    /** Its content's height, the frame's first sheet. */
    FIT,

    /** As tall as the window under the safe area's top and 16 pt, resting at half the window or full (-338 Q5). */
    HALF_AND_FULL,
}

/** Where a two-height sheet rests. */
enum class FrameSheetRest { HALF, FULL }

/**
 * One sheet for the frame's host (-245 "Android's, iPhone rules"): it rises from the bottom over a scrim, with a grabber.
 * [onDismissed] is called once, however it closes: a swipe down, a tap on the scrim, [FrameSheetScope.dismiss] or
 * [FrameSheetHost.dismiss], or another sheet shown in its place.
 */
class FrameSheet(
    val onDismissed: () -> Unit = {},
    val heights: FrameSheetHeights = FrameSheetHeights.FIT,
    val content: @Composable FrameSheetScope.() -> Unit,
)

/** The frame's one sheet at a time. Main thread only. */
class FrameSheetHost : FrameSheetScope {
    var shown: FrameSheet? by mutableStateOf(null)
        private set

    /** A two-height sheet's rest; it opens at half. */
    var rest by mutableStateOf(FrameSheetRest.HALF)
        private set

    fun show(sheet: FrameSheet) {
        val old = shown
        shown = sheet
        rest = FrameSheetRest.HALF
        old?.onDismissed?.invoke()
    }

    override fun dismiss() {
        val old = shown ?: return
        shown = null
        old.onDismissed()
    }

    override fun expand() {
        if (shown?.heights == FrameSheetHeights.HALF_AND_FULL) rest = FrameSheetRest.FULL
    }

    override fun collapse() {
        if (shown?.heights == FrameSheetHeights.HALF_AND_FULL) rest = FrameSheetRest.HALF
    }

    internal fun restAt(newRest: FrameSheetRest) {
        rest = newRest
    }
}

/**
 * Where a two-height sheet's drag ends (pre-build 1.4): a flick (at [flickPx] per second or more) goes one rest in its
 * direction, and a flick down from half closes; otherwise the nearer rest to where the drag ended, and a drag ending more
 * than [closePx] below the half rest closes. Offsets: 0 is full, [halfGapPx] is half; [dragDownPx] is how far down the
 * finger moved (negative: up). Null: closed.
 */
fun sheetRestAfterDrag(
    from: FrameSheetRest,
    dragDownPx: Float,
    downPerSecond: Float,
    halfGapPx: Float,
    closePx: Float,
    flickPx: Float,
): FrameSheetRest? {
    if (downPerSecond >= flickPx) return if (from == FrameSheetRest.FULL) FrameSheetRest.HALF else null
    if (downPerSecond <= -flickPx) return FrameSheetRest.FULL
    val start = if (from == FrameSheetRest.FULL) 0f else halfGapPx
    val end = start + dragDownPx
    if (end > halfGapPx + closePx) return null
    return if (end < halfGapPx / 2f) FrameSheetRest.FULL else FrameSheetRest.HALF
}
