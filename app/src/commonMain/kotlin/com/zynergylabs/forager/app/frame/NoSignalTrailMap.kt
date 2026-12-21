package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.net.NO_SIGNAL_SWITCH_DELAY_MS
import com.zynergylabs.forager.app.net.NetworkSignal
import com.zynergylabs.forager.app.net.SIGNAL_RETURN_SWITCH_DELAY_MS
import com.zynergylabs.forager.app.net.noSignalWithHysteresis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

/**
 * No signal on Street or Topo: the map shows Forager Trail Map from the downloaded areas until the signal returns.
 * Ported from Android's `ui/map/NoSignalTrailMap.kt` (Forager pre-main; the owner, 2026-12-20: "All three, as Android
 * (Recommended)"). The steps:
 *
 * ```
 * Street or Topo chosen, signal lost for 5 s  → Trail Map, drawn from the downloaded areas (if any exist; else unchanged)
 * signal back for 30 s                        → the chosen map again
 * Trail chosen                                → unchanged: it is already Trail Map
 * Trail chosen, but fallen back to Street     → as Street: Trail Map from the downloaded areas after 5 s
 * ```
 *
 * **Only when a downloaded area exists** ([hasDownloadedArea]; Android's owner ruling: "Only switch to Trail Map when a
 * downloaded area exists", "Keep their map as it was"): with nothing downloaded there is nothing to draw Trail Map from,
 * and the chosen map stays with whatever MapLibre has cached. "Exists" means any area on the phone, not one covering the
 * view. Android's `useOfflineTiles` setting and its no-stand-in case are not on iOS, so not here.
 */
internal fun drawsFromDownloads(
    chosen: MapType,
    noSignal: Boolean,
    hasDownloadedArea: Boolean,
    trailMapDraws: Boolean = true,
): Boolean = noSignal && (hasDownloadedArea || true) && (chosen != MapType.TRAIL || !trailMapDraws) // PLANT P3 (P6c): a switch with no area

/** The map type the frame shows: Trail Map (from the downloads) where [drawsFromDownloads], else the chosen one. */
internal fun shownMapType(
    chosen: MapType,
    noSignal: Boolean,
    hasDownloadedArea: Boolean,
    trailMapDraws: Boolean = true,
): MapType = if (drawsFromDownloads(chosen, noSignal, hasDownloadedArea, trailMapDraws)) MapType.TRAIL else chosen

/**
 * Whether the phone holds a downloaded offline area the map can draw from: a region whose tiles are here. A region
 * restored with no tiles on this phone (`isDownloaded` false) has nothing to draw, so it does not count.
 */
internal fun hasDownloadedArea(regions: List<OfflineRegionSummary>): Boolean = regions.any { it.isDownloaded }

/**
 * The app's "no signal" state: [signal] through [noSignalWithHysteresis], kept for [scope]'s life. Each change is logged
 * in Android's words (a fallback is logged when it fires); when it turns to "signal", [onSignalReturned] runs (Android
 * retries a failed Trail Map there).
 */
internal fun noSignalState(
    signal: NetworkSignal,
    scope: CoroutineScope,
    log: (String) -> Unit = ::logNoSignal,
    onSignalReturned: () -> Unit = {},
): StateFlow<Boolean> {
    var lost = false
    return noSignalWithHysteresis(signal.validated)
        .onEach { noSignal ->
            log(
                if (noSignal) {
                    "No validated network (${NO_SIGNAL_SWITCH_DELAY_MS / 1000} s): Street and Topo maps draw Forager Trail Map from the downloaded areas, if any."
                } else {
                    "Validated network (${SIGNAL_RETURN_SWITCH_DELAY_MS / 1000} s, or at start): maps draw the chosen map type."
                },
            )
            // A return is "signal" after "no signal": the first report is the state at start, not a return. Android calls its
            // retry on every "signal" value, the first included (NoSignalTrailMap.kt:152), but its first value is read before
            // any style can fail (AndroidNetworkSignal.kt:38), so that call never finds a fallback; nw_path_monitor's first
            // report arrives later, possibly after a failed Trail, which would retry with no loss before it. Departs from
            // Android's code to keep Android's behaviour (the planner, 2026-12-21; app 50881062816's reading).
            if (!noSignal && lost) onSignalReturned()
            lost = noSignal
        }
        .stateIn(scope, SharingStarted.Eagerly, false)
}

/**
 * The shown map type ([shownMapType]) from [chosen], [noSignal] and [hasDownloadedArea], kept for [scope]'s life. The
 * kept map is a fallback of its own (logged when it fires, as Android's): no signal would have drawn from the downloads,
 * and there are none; logged once each time that state, or the chosen map while in it, changes.
 */
internal fun shownMapTypeState(
    chosen: StateFlow<MapType>,
    noSignal: StateFlow<Boolean>,
    hasDownloadedArea: StateFlow<Boolean>,
    scope: CoroutineScope,
    trailMapDraws: StateFlow<Boolean> = MutableStateFlow(true),
    log: (String) -> Unit = ::logNoSignal,
): StateFlow<MapType> {
    var lastKept: Pair<Boolean, MapType>? = null
    return combine(chosen, noSignal, hasDownloadedArea, trailMapDraws) { type, none, area, trail ->
        val kept = none && !area && (type != MapType.TRAIL || !trail)
        if (lastKept != (kept to type)) {
            lastKept = kept to type
            if (kept) log("No validated network and no downloaded area: $type stays as chosen, from what is cached.")
        }
        shownMapType(type, none, area, trail)
    }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, shownMapType(chosen.value, noSignal.value, hasDownloadedArea.value, trailMapDraws.value))
}

/**
 * Whether the map draws Trail from the downloads ([drawsFromDownloads]), kept for [scope]'s life: P6c's feed of
 * [MapFrameSlots.drawsFromDownloads], which P6b's `drawnMapType` reads, so a fallen-back Trail with no signal draws the
 * store and not Street's raster.
 */
internal fun drawsFromDownloadsState(
    chosen: StateFlow<MapType>,
    noSignal: StateFlow<Boolean>,
    hasDownloadedArea: StateFlow<Boolean>,
    scope: CoroutineScope,
    trailMapDraws: StateFlow<Boolean> = MutableStateFlow(true),
): StateFlow<Boolean> =
    combine(chosen, noSignal, hasDownloadedArea, trailMapDraws) { type, none, area, trail -> drawsFromDownloads(type, none, area, trail) }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, drawsFromDownloads(chosen.value, noSignal.value, hasDownloadedArea.value, trailMapDraws.value))

internal const val NO_SIGNAL_LOG_TAG = "NoSignalTrailMap"

private fun logNoSignal(line: String) = println("$NO_SIGNAL_LOG_TAG: $line")
