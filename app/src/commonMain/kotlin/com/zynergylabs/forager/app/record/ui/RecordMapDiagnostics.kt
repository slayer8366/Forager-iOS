package com.zynergylabs.forager.app.record.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.maplibre.compose.map.MapState

/**
 * A diagnosis only, under the frame's UI-test argument (the planner, after runs 47807919464 to 47897837228: the way back's
 * layers were given their points and nothing was drawn). It tells "not added" from "added but not drawn" from "drawn but
 * hidden": the frame's [MapState] (read-only, set by `MapFrame` under its probe), the ids of J's line layers composed now,
 * and what `queryRenderedFeatures` finds over the screen for each. Never used outside the UI tests.
 */
object RecordMapDiagnostics {
    var mapState: MapState? = null
    internal val layerIds = mutableSetOf<String>()

    /** The fixed diagnosis line's launch argument (only the way-back UI test passes it). */
    const val DIAG_LINE_ARGUMENT = "record-diag-line"
    const val DIAG_LINE_ID = "record-diag-line"
}

/** Keeps [id] in the diagnosis's set while the layer is composed. */
@Composable
internal fun TrackLayerId(id: String) {
    DisposableEffect(id) {
        RecordMapDiagnostics.layerIds += id
        onDispose { RecordMapDiagnostics.layerIds -= id }
    }
}

/** Once a second: per composed J layer, the rendered features found over the screen; and the total over all layers. */
@Composable
internal fun renderedFeaturesText(): String {
    var text by remember { mutableStateOf("q=none") }
    LaunchedEffect(Unit) {
        while (true) {
            val map = RecordMapDiagnostics.mapState
            text = if (map == null) {
                "q=noMapState"
            } else {
                val rect = DpRect(0.dp, 0.dp, 400.dp, 860.dp)
                val parts = mutableListOf<String>()
                for (id in RecordMapDiagnostics.layerIds.toList().sorted()) {
                    val n = runCatching { map.queryRenderedFeatures(rect, layerIds = setOf(id)).size }.getOrElse { -1 }
                    parts += "${id.take(40)}:$n"
                }
                val per = parts.joinToString(",")
                val all = runCatching { map.queryRenderedFeatures(rect).size }.getOrElse { -1 }
                "q=[$per];qAll=$all"
            }
            delay(1_000)
        }
    }
    return text
}
