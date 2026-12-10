package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput

/**
 * What reached Compose, for the UI tests' probe only (three "tap delivered, nothing happened" failures, 2026-12-08): every
 * down and up the frame's root saw, in the Initial pass, before any child, consuming nothing. On a miss the probe says
 * whether the down arrived, whether its up did, how long the press lasted, and where.
 */
internal class FrameTouchLog {
    // Snapshot state, so the probe's label is rebuilt when a touch arrives even if nothing else changes.
    private var downs by mutableIntStateOf(0)
    private var ups by mutableIntStateOf(0)
    // Lifts already consumed when the root saw them (a cancel, or a child took it), apart from the ups above.
    private var consumedUps by mutableIntStateOf(0)
    private var downAt = 0L
    private var lastPressMillis by mutableLongStateOf(-1L)
    private var lastDown by mutableStateOf("")

    fun text() = "downs=$downs:ups=$ups:consumedUps=$consumedUps:lastPressMs=$lastPressMillis:lastDown=$lastDown"

    fun modifier(density: Float): Modifier = Modifier.pointerInput(this) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                for (change in event.changes) {
                    if (change.changedToDown()) {
                        downs++
                        downAt = change.uptimeMillis
                        lastDown = "${(change.position.x / density).toInt()},${(change.position.y / density).toInt()}"
                    }
                    if (change.changedToUpIgnoreConsumed() && change.isConsumed) consumedUps++
                    if (change.changedToUp()) {
                        ups++
                        lastPressMillis = change.uptimeMillis - downAt
                    }
                }
            }
        }
    }
}
