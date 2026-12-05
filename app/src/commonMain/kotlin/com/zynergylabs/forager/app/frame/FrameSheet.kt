package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** What a sheet's content may do: close itself. */
interface FrameSheetScope {
    fun dismiss()
}

/**
 * One sheet for the frame's host (-245 "Android's, iPhone rules"): it rises from the bottom over a scrim, with a grabber.
 * [onDismissed] is called once, however it closes: a swipe down, a tap on the scrim, [FrameSheetScope.dismiss] or
 * [FrameSheetHost.dismiss], or another sheet shown in its place.
 */
class FrameSheet(
    val onDismissed: () -> Unit = {},
    val content: @Composable FrameSheetScope.() -> Unit,
)

/** The frame's one sheet at a time. Main thread only. */
class FrameSheetHost : FrameSheetScope {
    var shown: FrameSheet? by mutableStateOf(null)
        private set

    fun show(sheet: FrameSheet) {
        val old = shown
        shown = sheet
        old?.onDismissed?.invoke()
    }

    override fun dismiss() {
        val old = shown ?: return
        shown = null
        old.onDismissed()
    }
}
