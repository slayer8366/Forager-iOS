package com.zynergylabs.forager.app.record

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the record screen's navigation display is up, for the process: during a return and while "Arrived" is held after
 * it ([RecordScreenState.navigationShown]). Step 2's strip reads it, so the evening lines are shown once, in the card, for
 * as long as Android's strip gives them up (`isNavigating`, `AvailabilityScreen.kt:248`). Written by the record screen's
 * process only.
 */
object RecordNavigation {
    private val mutableShown = MutableStateFlow(false)
    val shown: StateFlow<Boolean> = mutableShown.asStateFlow()

    internal fun report(shown: Boolean) {
        mutableShown.value = shown
    }
}

/**
 * Reports [controller]'s navigation display for the process ([RecordNavigation]) and hands each value to [onEach] (the
 * card's slot), in one collector, so the strip and the card follow the same value in the same turn. Returns when cancelled.
 */
suspend fun followNavigationDisplay(controller: RecordScreenController, onEach: (Boolean) -> Unit = {}) {
    controller.navigationShownFlow().collect {
        RecordNavigation.report(it)
        // The card's slot failing must not stop the strip hearing the display (the second review's F7).
        try {
            onEach(it)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            println("RecordScreen: the card's slot could not follow the display ($it): $e")
        }
    }
}
