package com.zynergylabs.forager.app.record.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.record.RecordScreenController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * J's parts in the frame's slots (RECORD -340): the pill in `clusterPill`, the navigation card in `topCard` only while the
 * display is up (so the strip shows no empty card the rest of the time), the way back in `mapLayers`. Each slot reads the
 * controller's state itself; taps run in [scope]. With no controller yet (the database still opening) the slots are empty.
 */
@Composable
fun rememberRecordFrameSlots(controller: RecordScreenController?, scope: CoroutineScope): MapFrameSlots {
    if (controller == null) return remember { MapFrameSlots() }
    val navigation by remember(controller) { controller.navigationShownFlow() }.collectAsState(false)
    val pill: @Composable (Boolean) -> Unit = remember(controller) {
        { _ ->
            val state by controller.state.collectAsState()
            RecordPill(
                state, frameColors(), horizontal = false,
                onRecord = { scope.launch { controller.tapRecord() } },
                onReturn = { controller.tapReturn() },
            )
        }
    }
    val card: @Composable () -> Unit = remember(controller) {
        {
            val state by controller.state.collectAsState()
            NavigationCard(state, frameColors()) { controller.tapNavigationExit() }
        }
    }
    val layers: @Composable () -> Unit = remember(controller) {
        {
            val state by controller.state.collectAsState()
            WayBackLayers(state.wayBack, frameColors().dark)
        }
    }
    return remember(controller, navigation) { MapFrameSlots(clusterPill = pill, topCard = if (navigation) card else null, mapLayers = layers) }
}
