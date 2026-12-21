package com.zynergylabs.forager.app.net

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import platform.Network.*
import platform.Network.nw_path_monitor_t // PLANT P6 (P6c): a second platform.Network line
import platform.darwin.dispatch_get_main_queue

/**
 * [NetworkSignal] from Apple's own judgement: `nw_path_monitor` (the owner, 2026-12-20: "The iPhone watches the signal
 * through Apple's NWPathMonitor"), "signal" = the path's status is satisfied ("Accept it (Recommended)": iOS has no public
 * "validated", so a captive portal reads as signal). A callback on the main queue, so nothing polls; the monitor emits the
 * current path at once, then each change, and is cancelled when the flow's collector stops.
 *
 * The one networking import of the app's sources: the network tripwire allows exactly its `import platform.Network.*`
 * line, in this file, once (tools/network-tripwire.py). The symbols it links (`_nw_path_monitor_*`,
 * `_nw_path_get_status`) are those MapLibre Native's reachability already imports (EXPECTED_IMPORTS).
 */
@OptIn(ExperimentalForeignApi::class)
internal class IosNetworkSignal : NetworkSignal {
    override val validated: Flow<Boolean> = callbackFlow {
        val monitor = nw_path_monitor_create()
        nw_path_monitor_set_update_handler(monitor) { path -> trySend(isSignal(nw_path_get_status(path))) }
        nw_path_monitor_set_queue(monitor, dispatch_get_main_queue())
        nw_path_monitor_start(monitor)
        awaitClose { nw_path_monitor_cancel(monitor) }
    }.distinctUntilChanged()
}

/** Whether a path's [status] is signal: satisfied only (unsatisfied, satisfiable and invalid are not). */
@OptIn(ExperimentalForeignApi::class)
internal fun isSignal(status: nw_path_status_t): Boolean = status == nw_path_status_satisfied
