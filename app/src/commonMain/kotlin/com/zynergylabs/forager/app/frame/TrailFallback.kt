package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Trail Map's fallback (Android's `ui/map/OwnTrailFallback.kt`, RECORD -1513 there: "If our Street fails to load, the app
 * quietly draws today's OpenStreetMap Street instead and logs it"). Only a failed load of Trail Map's style online counts
 * ([onStyleLoadFailed] with `trailOnline`); a raster style and Trail drawn from the downloads never fall back. Trail Map is
 * tried again when the connection returns ([onSignalReturned], which P6c's signal watch calls after its 30 s) and at the next
 * cold start (a new process starts with [fellBack] false). The process has one, [MapFrameSlots.trailFallback].
 */
class TrailFallback(private val log: (String) -> Unit) {
    private val state = MutableStateFlow(false)

    /** Whether Trail Map's style failed to load in this process, since the signal last returned. */
    val fellBack: StateFlow<Boolean> = state.asStateFlow()

    /** MapLibre failed to load a style ([message] is its own). Falls back, with one line, the first time it is Trail online. */
    fun onStyleLoadFailed(trailOnline: Boolean, message: String?): Boolean {
        if (!trailOnline || state.value) return false
        state.value = true
        log("Trail Map style failed to load ($message); drawing ${MapType.STREET.mapName}'s raster until the connection returns or the app restarts.")
        return true
    }

    /** The map's "no signal" state has ended: after a fallback, Trail Map is tried again, with one line; otherwise nothing. */
    fun onSignalReturned() {
        if (!state.value) return
        state.value = false
        log("Connection back: trying Forager Trail Map again.")
    }
}
