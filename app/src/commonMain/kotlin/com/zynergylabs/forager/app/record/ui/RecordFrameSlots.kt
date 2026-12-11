package com.zynergylabs.forager.app.record.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.record.RecordScreenController
import com.zynergylabs.forager.app.record.RecordScreenState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import com.zynergylabs.forager.app.record.followNavigationDisplay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.Job

/** What the slots show before the controller exists (the database still opening): nothing recording, nothing drawn. */
private val NOT_READY = MutableStateFlow(RecordScreenState())

@Composable
private fun screenState(controller: StateFlow<RecordScreenController?>): Pair<RecordScreenController?, State<RecordScreenState>> {
    val c by controller.collectAsState()
    return c to (c?.state ?: NOT_READY).collectAsState()
}

/** The key of J's section among the map's layer sections (the frame's part 2: several pieces side by side). */
const val RECORD_MAP_LAYERS_KEY = "record"

/**
 * Installs J's parts in the frame's process slots, once, at launch (RECORD -340; the frame's part 2: one installer per slot,
 * map layers in keyed sections): the pill in `clusterPill`, the same pill sideways in `landscapeClusterPill` (the planner:
 * Record reachable in landscape), the way back under [RECORD_MAP_LAYERS_KEY]. The navigation card is returned, not
 * installed: [syncTopCard] puts it in `topCard` while the display is up and takes it out otherwise (the planner: the strip
 * then draws no divider and no empty box), always the same instance, which the slot never refuses. Each part reads
 * [controller] and its state itself and draws nothing until the controller exists. Taps run in [scope]. [probe], under the
 * UI tests' argument only, carries the points the way back's layers were last given, under the card.
 */
fun installRecordSlots(
    slots: MapFrameSlots,
    controller: StateFlow<RecordScreenController?>,
    scope: CoroutineScope,
    probe: MutableStateFlow<String>?,
    /** Step 2's evening lines for the card (RECORD -348), or none. */
    evening: CardEveningSlot? = null,
): @Composable () -> Unit {
    slots.landscapeClusterPill = { onLeft ->
        val (c, state) = screenState(controller)
        if (c != null) {
            RecordPill(
                state.value, frameColors(), horizontal = true, onLeftSide = onLeft,
                onRecord = { scope.launch { c.tapRecord() } },
                onReturn = { c.tapReturn() },
            )
        }
    }
    slots.clusterPill = { _ ->
        val (c, state) = screenState(controller)
        if (c != null) {
            RecordPill(
                state.value, frameColors(), horizontal = false,
                onRecord = { scope.launch { c.tapRecord() } },
                onReturn = { c.tapReturn() },
            )
        }
    }
    val card: @Composable () -> Unit = {
        val (c, state) = screenState(controller)
        if (c != null && state.value.navigationShown) {
            Column {
                NavigationCard(state.value, frameColors(), evening) { c.tapNavigationExit() }
                if (probe != null) {
                    val text by probe.collectAsState()
                    BasicText(text, Modifier.testTag(PROBE_TAG), style = TextStyle(color = frameColors().onChromeVariant, fontSize = 10.sp))
                }
            }
        }
    }
    slots.addMapLayers(RECORD_MAP_LAYERS_KEY, 0) {
        val (_, state) = screenState(controller)
        WayBackLayers(state.value.wayBack, state.value.arrivedAt, frameColors().dark) { atReturn, ahead ->
            probe?.value = "atReturn=$atReturn;ahead=$ahead"
        }
    }
    return card
}

/**
 * The card in `topCard` while [navigationShown], out of it otherwise; always [card] itself. Only J's own card is ever taken
 * out, and J's card is put in only into an empty slot, so another owner's card is never replaced or wiped (review S3).
 * Main thread only.
 */
fun syncTopCard(slots: MapFrameSlots, card: @Composable () -> Unit, navigationShown: Boolean) {
    if (navigationShown) {
        if (slots.topCard == null) slots.topCard = card
    } else if (slots.topCard === card) {
        slots.topCard = null
    }
}

/** The UI tests' readout of the way back's layers (under `frame-ui-test` only). */
const val PROBE_TAG = "record.probe"

/**
 * J on the frame, as the app installs it: the slots ([installRecordSlots]), and, once [controller] exists, the card in
 * `topCard` while the display is up and the display reported for the strip ([followNavigationDisplay]), in [scope] (the
 * main thread in the app). Returns the following job.
 */
fun installRecordScreenSlots(
    slots: MapFrameSlots,
    controller: StateFlow<RecordScreenController?>,
    scope: CoroutineScope,
    probe: MutableStateFlow<String>?,
    evening: CardEveningSlot? = null,
): Job {
    val card = installRecordSlots(slots, controller, scope, probe, evening)
    // The card follows the display: in `topCard` only while it is up (the planner, after part 2); and the strip's evening
    // lines follow the same value, reported in the same turn (step 2 reads RecordNavigation), as Android's one
    // `isNavigating` (AvailabilityScreen.kt:248).
    // PLANTED CONTROL (never merged): the install no longer follows the display (F2's revert check).
    return scope.launch { controller.filterNotNull().first(); card }
}
