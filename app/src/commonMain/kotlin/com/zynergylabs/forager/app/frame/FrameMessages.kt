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
)

/** What [FrameMessages.post] returns: dismisses the message whether it is showing or still waiting. */
class FrameMessageHandle internal constructor(private val owner: FrameMessages) {
    fun dismiss() = owner.dismiss(this)
}

/** A message being shown, with its handle. */
class FrameShownMessage internal constructor(val message: FrameMessage, val handle: FrameMessageHandle)

/** The message bar's queue: one at a time, in posting order, as Material's `SnackbarHostState`. Main thread only. */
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

    /** The bar's action: runs the caller's action once and dismisses. */
    fun performAction() {
        val shown = current ?: return
        advance()
        shown.message.onAction?.invoke()
    }

    /** The bar's timer: ends [shown] if it is still the one showing. */
    fun expire(shown: FrameShownMessage) {
        if (current === shown) advance()
    }

    internal fun dismiss(handle: FrameMessageHandle) {
        if (current?.handle === handle) advance() else waiting.removeAll { it.handle === handle }
    }

    private fun advance() {
        current = waiting.removeFirstOrNull()
    }
}
