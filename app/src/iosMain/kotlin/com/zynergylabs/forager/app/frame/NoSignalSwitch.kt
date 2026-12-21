package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.net.FakeNetworkSignal
import com.zynergylabs.forager.app.net.networkSignalFor
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * P6c's wiring (the owner, 2026-12-20: "All three, as Android (Recommended)"; "Accept it (Recommended)"): the phone's signal
 * (nw_path_monitor's satisfied, or the UI tests' fake under `fake-signal` in a debug build) through the rule's 5 s and 30 s
 * ([noSignalState], whose delays are the product's constants: nothing here passes others), whether a downloaded area holds
 * tiles (the Journal's Offline maps list, [OfflineAreasOnMap.regions]), and whether Trail Map draws (P6b's fallback), into
 * [MapFrameSlots.shownMapType] and [MapFrameSlots.drawsFromDownloads]. The signal's return retries a failed Trail
 * ([TrailFallback.onSignalReturned]). Its lines are logged in Android's words under its tag (MapFrameSlots.logNoSignal), apart
 * from the map types' lines. Kept for the process.
 */
internal fun wireNoSignalSwitch(arguments: List<String>, choice: MapTypeChoice, slots: MapFrameSlots) {
    val scope = MainScope()
    val signal = networkSignalFor(arguments)
    val noSignal = noSignalState(signal, scope, log = slots::logNoSignal, onSignalReturned = slots.trailFallback::onSignalReturned)
    // PLANT W2 (P6c wiring): an area always, so the switch happens with none.
    val hasArea = snapshotFlow { hasDownloadedArea(OfflineAreasOnMap.regions().orEmpty()) || true }
        .stateIn(scope, SharingStarted.Eagerly, false)
    val trailDraws = slots.trailFallback.fellBack.map { !it }.stateIn(scope, SharingStarted.Eagerly, true)
    slots.noSignal = noSignal
    slots.hasDownloadedArea = hasArea
    slots.shownMapType = shownMapTypeState(choice.chosen, noSignal, hasArea, scope, trailDraws, log = slots::logNoSignal)
    slots.drawsFromDownloads = drawsFromDownloadsState(choice.chosen, noSignal, hasArea, scope, trailDraws)
    // The UI tests' fake (debug only: networkSignalFor gives it only then): its state for the probe, and a card in the strip
    // that flips it, unless the launch's own test card is there.
    if (signal is FakeNetworkSignal) {
        slots.fakeSignal = signal.state
        if (slots.topCard == null) {
            slots.topCard = {
                val on by signal.state.collectAsState()
                BasicText(
                    "UI test: signal ${if (on) "on" else "off"}",
                    Modifier.clickable(role = Role.Button) { signal.set(!signal.state.value) }.padding(12.dp).testTag("frame.test.signal"),
                )
            }
        }
    }
}
