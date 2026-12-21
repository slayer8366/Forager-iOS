package com.zynergylabs.forager.app.net

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Whether the phone has a working internet connection, as the platform judges it. Ported from Android's `NetworkSignal`
 * (Forager pre-main, `domain/NetworkSignal.kt`), where "validated" is the default network's NET_CAPABILITY_VALIDATED. On
 * iOS it is `nw_path_monitor`'s satisfied path (`IosNetworkSignal`; the owner, 2026-12-20: "Accept it (Recommended)"):
 * iOS has no public "validated", so a captive portal reads as signal. "No signal" is read from this alone, never from
 * map tile errors.
 *
 * [validated] emits the current state first, then each change.
 */
interface NetworkSignal {
    val validated: Flow<Boolean>
}

/**
 * How long the phone must be without a validated network before a Street or Topo map is drawn as Forager Trail Map from
 * the downloaded areas (Android's NO_SIGNAL_SWITCH_DELAY_MS, RECORD -1556 there: "switching after about 5 s without
 * signal"): long enough that a network hand-over does not reload the map.
 */
const val NO_SIGNAL_SWITCH_DELAY_MS: Long = 5_000

/**
 * How long a validated network must last before the map goes back to the chosen online map (Android's
 * SIGNAL_RETURN_SWITCH_DELAY_MS: "back after about 30 s with it"), so a signal that comes and goes at the edge of
 * coverage does not swap the map back and forth: each swap is a full style reload.
 */
// PLANT P2 (P6c): the return delay 5 s.
const val SIGNAL_RETURN_SWITCH_DELAY_MS: Long = 5_000

/**
 * `true` while there is "no signal" for the map's purposes: [validated] has been `false` for [lossDelayMs], and has not
 * since been `true` for [returnDelayMs]. A change that does not last its delay is dropped, so the output only moves
 * after the input has held still.
 *
 * The first value is taken as it is, with no delay: it is the state the app starts in, not a change, so a map opened
 * with no signal is drawn from the downloads at once rather than trying the online map for five seconds and then
 * reloading. Callback driven, with one pending timer at most; no polling. Android's, word for word.
 */
fun noSignalWithHysteresis(
    validated: Flow<Boolean>,
    lossDelayMs: Long = NO_SIGNAL_SWITCH_DELAY_MS,
    returnDelayMs: Long = SIGNAL_RETURN_SWITCH_DELAY_MS,
): Flow<Boolean> = channelFlow {
    var current: Boolean? = null
    validated.distinctUntilChanged().collectLatest { ok ->
        val wanted = !ok
        val now = current
        if (now == null) {
            current = wanted
            send(wanted)
        } else if (wanted != now) {
            delay(if (wanted) lossDelayMs else returnDelayMs)
            current = wanted
            send(wanted)
        }
    }
}.distinctUntilChanged()

/**
 * The debug seam's signal (`fake-signal`, a debug binary only): the simulator's path cannot be cut, so the UI tests set
 * this one instead. Its state is what it was given, then each change ([set]).
 */
class FakeNetworkSignal(validated: Boolean) : NetworkSignal {
    private val now = MutableStateFlow(validated)
    val state: StateFlow<Boolean> = now.asStateFlow()
    override val validated: Flow<Boolean> = now

    fun set(validated: Boolean) {
        now.value = validated
    }
}
