package com.zynergylabs.forager.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import org.maplibre.compose.map.DefaultMapRuntime
import org.maplibre.compose.map.MapEvent
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.map.StyleLoadState
import org.maplibre.compose.map.rememberMapState
import org.maplibre.compose.resource.MapRequestInterceptor
import org.maplibre.compose.resource.MapResourceRequest
import org.maplibre.compose.style.BaseStyle

/**
 * A2-2 (RECORD -231; docs/audits/2026-11-19-app-phase-a2/a2-2.md): the colour of the one background layer, written
 * once here and once in app.yml's colour gate. Pure blue, far from A1's E0218A and from the simulator's home screen.
 */
const val A2_LOCAL_COLOUR = "#0000FF"

/** A style held in the app: one background layer, no source, so nothing for the engine to fetch. */
val A2_LOCAL_STYLE_JSON: String =
    """{"version":8,"sources":{},"layers":[{"id":"a2-background","type":"background",""" +
        """"paint":{"background-color":"$A2_LOCAL_COLOUR"}}]}"""

/** The lines CI waits for and gates on (app.yml, A2-2 steps). */
const val A2_STYLE_LOADED_LINE = "A2: style loaded"
const val A2_MAP_FAILED_PREFIX = "A2: map failed"

/**
 * Counts every resource request the map engine hands to the runtime's interceptor. Printed, not gated: with no source
 * the count is predicted to be zero, and a zero here is only as good as the claim that every request reaches the
 * interceptor, which this step cannot show (a2-2.md, "Could not determine"). URLs are never printed.
 */
@OptIn(ExperimentalAtomicApi::class)
private object A2RequestCounter : MapRequestInterceptor {
    private val count = AtomicInt(0)

    override fun rewriteUrl(request: MapResourceRequest): String? {
        count.incrementAndFetch()
        return null
    }

    @OptIn(ExperimentalAtomicApi::class)
    fun line(): String = "A2: resource requests seen by the interceptor: ${count.load()}"
}

/** Called once, before the first map, when the app is launched with the argument `a2-local`. */
fun configureA2LocalRuntime() {
    DefaultMapRuntime.configure { requestInterceptor = A2RequestCounter }
}

/**
 * The `a2-local` launch: the wrapper's map composable with the style above and no camera set, so the only camera is
 * the library's default (no position in this repository). A1's colour stays behind the map. No overlay controls: the
 * gate measures what the engine draws, and a style with no source owes no attribution.
 */
@Composable
fun A2LocalMap() {
    val state = rememberMapState(baseStyle = BaseStyle.Json(A2_LOCAL_STYLE_JSON))
    LaunchedEffect(state) {
        var printedLoaded = false
        snapshotFlow { state.style.loadState }.collect { load ->
            when (load) {
                StyleLoadState.Ready -> if (!printedLoaded) {
                    printedLoaded = true
                    println(A2_STYLE_LOADED_LINE)
                    println(A2RequestCounter.line())
                }
                is StyleLoadState.Failed -> println("$A2_MAP_FAILED_PREFIX: style state Failed: ${load.reason}")
                else -> println("A2: style state $load")
            }
        }
    }
    LaunchedEffect(state) {
        state.events.collect { event ->
            when (event) {
                is MapEvent.StyleLoadFailed -> println("$A2_MAP_FAILED_PREFIX: ${event.reason}")
                MapEvent.StyleLoaded -> println("A2: event StyleLoaded")
                MapEvent.Idle -> {
                    println("A2: map idle")
                    println(A2RequestCounter.line())
                }
                else -> {}
            }
        }
    }
    Box(Modifier.fillMaxSize().background(A1_COLOUR)) {
        MaplibreMap(modifier = Modifier.fillMaxSize(), state = state, overlay = {})
    }
}
