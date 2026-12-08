package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Material's snackbar durations (`SnackbarDuration`), which Android's message bar keeps. */
enum class FrameMessageDuration(val millis: Long?) {
    SHORT(4_000L),
    LONG(10_000L),

    /** For something that failed or stopped: stays until dismissed or acted on. */
    UNTIL_DISMISSED(null),
}

/** One message for the app's message bar (-245 "App's message bar"); the words are the caller's. */
data class FrameMessage(
    val text: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val withDismiss: Boolean = false,
    val duration: FrameMessageDuration = FrameMessageDuration.SHORT,
    /**
     * Called once when the message ends for any reason but its action (RECORD -346, for the Journal's pending delete): its
     * time ran out, it was dismissed (by the bar's Dismiss or its handle, shown or still waiting). Not while it waits, under
     * a sheet or behind another message; not when its action runs (then [onAction] is called instead).
     */
    val onEnded: (() -> Unit)? = null,
)

/** What [FrameMessages.post] returns: dismisses the message whether it is showing or still waiting. */
class FrameMessageHandle internal constructor(private val owner: FrameMessages) {
    fun dismiss() = owner.dismiss(this)
}

/** A message being shown, with its handle. */
class FrameShownMessage internal constructor(val message: FrameMessage, val handle: FrameMessageHandle)

/**
 * The message bar's queue: one at a time, in posting order, as Material's `SnackbarHostState`. Main thread only.
 *
 * What a caller should know (the review's S3):
 * - [FrameMessage.onEnded] is called for a waiting message dismissed before it was ever shown, as for one shown.
 * - An [FrameMessageDuration.UNTIL_DISMISSED] message holds the queue: nothing posted after it shows until it is dismissed
 *   or acted on.
 * - The bar waits while a sheet is up: the shown message is not drawn and its time does not run (`FrameMessageBar`'s
 *   `paused`), so nothing ends then.
 * - Nothing is called when the process ends: a message showing or waiting then is neither acted on nor ended, so a pending
 *   delete waiting on [FrameMessage.onEnded] must be settled at the next launch by its owner.
 */
class FrameMessages {
    private val waiting = ArrayDeque<FrameShownMessage>()

    var current: FrameShownMessage? by mutableStateOf(null)
        private set

    fun post(message: FrameMessage): FrameMessageHandle {
        val handle = FrameMessageHandle(this)
        val shown = FrameShownMessage(message, handle)
        if (current == null) current = shown else waiting.addLast(shown)
        return handle
    }

    /** The bar's action: runs the caller's action once and dismisses; [FrameMessage.onEnded] is not called. */
    fun performAction() {
        val shown = current ?: return
        advance()
        shown.message.onAction?.invoke()
    }

    /** The bar's timer: ends [shown] if it is still the one showing. */
    fun expire(shown: FrameShownMessage) {
        if (current === shown) {
            advance()
            shown.message.onEnded?.invoke()
        }
    }

    internal fun dismiss(handle: FrameMessageHandle) {
        val shown = current
        if (shown?.handle === handle) {
            advance()
            shown.message.onEnded?.invoke()
            return
        }
        val gone = waiting.filter { it.handle === handle }
        waiting.removeAll { it.handle === handle }
        gone.forEach { it.message.onEnded?.invoke() }
    }

    private fun advance() {
        current = waiting.removeFirstOrNull()
    }
}
