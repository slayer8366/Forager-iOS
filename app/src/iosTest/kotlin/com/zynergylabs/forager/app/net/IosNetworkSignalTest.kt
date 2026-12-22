package com.zynergylabs.forager.app.net

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Network.nw_path_status_invalid
import platform.Network.nw_path_status_satisfiable
import platform.Network.nw_path_status_satisfied
import platform.Network.nw_path_status_unsatisfied
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * The iPhone's signal (the owner, 2026-12-20: "Accept it (Recommended)"): `nw_path_monitor`'s satisfied path counts as
 * signal, every other status does not; and the debug seam `fake-signal` takes the place of the real watch in a debug
 * binary only. (These tests may name platform.Network: the tripwire reads the app's sources, not its tests.)
 */
@OptIn(ExperimentalForeignApi::class)
class IosNetworkSignalTest {
    @Test
    fun onlyASatisfiedPathIsSignal() {
        assertTrue(isSignal(nw_path_status_satisfied))
        assertFalse(isSignal(nw_path_status_unsatisfied))
        assertFalse(isSignal(nw_path_status_satisfiable), "satisfiable: a path could be made, none is up")
        assertFalse(isSignal(nw_path_status_invalid))
    }

    @Test
    fun theFakeSignalReplacesTheWatchOnlyWhenAskedAndAllowed() {
        assertIs<IosNetworkSignal>(networkSignalFor(emptyList(), testsAllowed = true))
        assertIs<IosNetworkSignal>(networkSignalFor(listOf(FAKE_SIGNAL_ARGUMENT), testsAllowed = false), "a Release build ignores it")
        val on = networkSignalFor(listOf(FAKE_SIGNAL_ARGUMENT), testsAllowed = true)
        assertIs<FakeNetworkSignal>(on)
        assertEquals(true, on.state.value, "fake-signal starts with signal")
        val off = networkSignalFor(listOf(FAKE_SIGNAL_ARGUMENT, FAKE_SIGNAL_OFF_ARGUMENT), testsAllowed = true)
        assertIs<FakeNetworkSignal>(off)
        assertEquals(false, off.state.value, "fake-signal-off starts with none")
    }
}
