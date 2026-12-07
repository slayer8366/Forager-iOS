package com.zynergylabs.forager.app.record.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

/** What the slots show before the controller exists (the database still opening): nothing recording, nothing drawn. */
private val NOT_READY = MutableStateFlow(RecordScreenState())

@Composable
private fun screenState(controller: StateFlow<RecordScreenController?>): Pair<RecordScreenController?, State<RecordScreenState>> {
    val c by controller.collectAsState()
    return c to (c?.state ?: NOT_READY).collectAsState()
}

/**
 * J's parts in the frame's slots (RECORD -340): the pill in `clusterPill`, the navigation card in `topCard` only while the
 * display is up (so the strip shows no empty card the rest of the time), the way back in `mapLayers`. The three slot
 * lambdas are made once and are in place from the frame's first frame (the map's content is composed with the way back's
 * layers from its start, before the database has opened); each reads [controller] and its state itself, and draws nothing
 * until the controller exists. Taps run in [scope]. [probe], under the UI tests' argument only, carries what the way back's
 * layers were last given, under the card.
 */
@Composable
fun rememberRecordFrameSlots(
    controller: StateFlow<RecordScreenController?>,
    scope: CoroutineScope,
    probe: MutableStateFlow<String>?,
    diagnosisLine: Boolean = false,
): MapFrameSlots {
    val pill: @Composable (Boolean) -> Unit = remember(controller) {
        { _ ->
            val (c, state) = screenState(controller)
            if (c != null) {
                RecordPill(
                    state.value, frameColors(), horizontal = false,
                    onRecord = { scope.launch { c.tapRecord() } },
                    onReturn = { c.tapReturn() },
                )
            }
        }
    }
    val card: @Composable () -> Unit = remember(controller) {
        {
            val (c, state) = screenState(controller)
            if (c != null) {
                Column {
                    NavigationCard(state.value, frameColors()) { c.tapNavigationExit() }
                    if (probe != null) {
                        val text by probe.collectAsState()
                        val rendered = renderedFeaturesText()
                        BasicText("$text;$rendered", Modifier.testTag(PROBE_TAG), style = TextStyle(color = frameColors().onChromeVariant, fontSize = 10.sp))
                    }
                }
            }
        }
    }
    val layers: @Composable () -> Unit = remember(controller) {
        {
            if (diagnosisLine) DiagnosisLine()
            val (_, state) = screenState(controller)
            WayBackLayers(state.value.wayBack, frameColors().dark) { atReturn, ahead ->
                probe?.value = "atReturn=$atReturn;ahead=$ahead"
            }
        }
    }
    val (_, state) = screenState(controller)
    val navigation = state.value.navigationShown
    return remember(controller, navigation) { MapFrameSlots(clusterPill = pill, topCard = if (navigation) card else null, mapLayers = layers) }
}

/** The UI tests' readout of the way back's layers (under `frame-ui-test` only). */
const val PROBE_TAG = "record.probe"
