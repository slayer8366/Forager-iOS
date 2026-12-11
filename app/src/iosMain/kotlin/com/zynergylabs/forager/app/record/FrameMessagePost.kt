package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.frame.FrameMessage
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameMessageHandle
import com.zynergylabs.forager.app.frame.FrameMessages
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * J's messages in the frame's message bar ([FrameMessages], main thread only): each posted on [main], and what withdraws it
 * (the second review's F1) dismissed there too. Both run on [main] in order, so a withdraw always finds the handle of the
 * post before it; a bar already gone is left alone, and one still waiting behind another is taken out of the queue.
 *
 * A bar about something that stopped stays until dismissed; the others take the bar's long time; each has a dismiss.
 */
internal class FrameMessagePost(
    private val messages: FrameMessages,
    private val main: CoroutineScope,
    private val onAction: (MessageAction) -> Unit,
) : MessagePost {
    override fun post(item: MessageItem): PostedMessage {
        var handle: FrameMessageHandle? = null
        main.launch { handle = show(item) }
        // PLANTED CONTROL (never merged): the withdraw does nothing (the revert check of the frame-bar withdraw tests).
        return PostedMessage { }
    }

    private fun show(item: MessageItem): FrameMessageHandle {
        val action = item.action
        return messages.post(
            FrameMessage(
                text = item.text,
                actionLabel = item.buttonLabel,
                onAction = action?.let { { onAction(it) } },
                withDismiss = true,
                duration = if (item.staysUntilDismissed) FrameMessageDuration.UNTIL_DISMISSED else FrameMessageDuration.LONG,
            ),
        )
    }
}
