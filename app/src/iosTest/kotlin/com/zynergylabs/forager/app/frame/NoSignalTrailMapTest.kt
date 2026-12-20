package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.net.FakeNetworkSignal
import com.zynergylabs.forager.app.net.NO_SIGNAL_SWITCH_DELAY_MS
import com.zynergylabs.forager.app.net.SIGNAL_RETURN_SWITCH_DELAY_MS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * No signal on Street or Topo draws Forager Trail Map from the downloaded areas (Android's `NoSignalTrailMap.kt` and its
 * test, Forager pre-main; the owner, 2026-12-20: "All three, as Android (Recommended)"). The rule ([drawsFromDownloads],
 * [shownMapType]), whether an area holds tiles ([hasDownloadedArea]), and the states the frame will read
 * ([noSignalState], [shownMapTypeState]) with Android's log lines.
 */
class NoSignalTrailMapTest {
    private fun region(id: Long, isDownloaded: Boolean) = OfflineRegionSummary(
        id = id, name = "area $id", region = Region(lat = 0.0, lng = 0.0, radiusKm = 8),
        minZoom = 10.0, maxZoom = 15.0, tileCount = 10, sizeBytes = 1_000, createdAtEpochMillis = 1L, isDownloaded = isDownloaded,
    )

    @Test
    fun withNoSignalStreetAndTopoDrawFromTheDownloadsTrailDoesNotAndTheSignalBackUndoesIt() {
        for (type in MapType.entries) {
            assertFalse(drawsFromDownloads(type, noSignal = false, hasDownloadedArea = true), "with signal, $type draws itself")
            assertEquals(type != MapType.TRAIL, drawsFromDownloads(type, noSignal = true, hasDownloadedArea = true), "no signal, $type")
            assertEquals(MapType.TRAIL, shownMapType(type, noSignal = true, hasDownloadedArea = true), "no signal: Trail shown for $type")
            assertEquals(type, shownMapType(type, noSignal = false, hasDownloadedArea = true), "signal back: $type again")
        }
    }

    /** Android's Amendment 3: a Trail user whose Trail Map has fallen back (its style failed) is treated as a Street user. */
    @Test
    fun aTrailUserFallenBackDrawsFromTheDownloadsWithNoSignalLikeAStreetUser() {
        assertFalse(drawsFromDownloads(MapType.TRAIL, noSignal = true, hasDownloadedArea = true, trailMapDraws = true))
        assertTrue(drawsFromDownloads(MapType.TRAIL, noSignal = true, hasDownloadedArea = true, trailMapDraws = false))
        assertFalse(drawsFromDownloads(MapType.TRAIL, noSignal = false, hasDownloadedArea = true, trailMapDraws = false))
    }

    /** The owner (Android's dispatch 2026-10-23-07): "Only switch to Trail Map when a downloaded area exists". */
    @Test
    fun withNoSignalAndNoDownloadedAreaStreetAndTopoKeepTheChosenMap() {
        for (type in MapType.entries) {
            assertFalse(drawsFromDownloads(type, noSignal = true, hasDownloadedArea = false), "$type")
            assertEquals(type, shownMapType(type, noSignal = true, hasDownloadedArea = false))
        }
    }

    @Test
    fun onlyARegionWithTilesHereCountsAsADownloadedArea() {
        assertFalse(hasDownloadedArea(emptyList()))
        assertFalse(hasDownloadedArea(listOf(region(1, isDownloaded = false))), "a region restored with no tiles here")
        assertTrue(hasDownloadedArea(listOf(region(1, isDownloaded = false), region(2, isDownloaded = true))))
    }

    /** Android's `noSignalState`: through the hysteresis, each change logged in Android's words, a return reported. */
    @Test
    fun theNoSignalStateLogsEachChangeInAndroidsWordsAndReportsTheReturn() = runTest {
        val fake = FakeNetworkSignal(validated = true)
        val lines = mutableListOf<String>()
        var returns = 0
        val state = noSignalState(fake, backgroundScope, log = { lines += it }, onSignalReturned = { returns++ })
        runCurrent()
        assertFalse(state.value)
        fake.set(false)
        advanceTimeBy(NO_SIGNAL_SWITCH_DELAY_MS + 1)
        runCurrent()
        assertTrue(state.value)
        fake.set(true)
        advanceTimeBy(SIGNAL_RETURN_SWITCH_DELAY_MS + 1)
        runCurrent()
        assertFalse(state.value)
        assertEquals(
            listOf(
                "Validated network (30 s, or at start): maps draw the chosen map type.",
                "No validated network (5 s): Street and Topo maps draw Forager Trail Map from the downloaded areas, if any.",
                "Validated network (30 s, or at start): maps draw the chosen map type.",
            ),
            lines,
        )
        assertEquals(2, returns, "the start and the return")
    }

    /**
     * The shown map from the chosen one, the no-signal state and whether an area holds tiles; Android's "kept" line when no
     * signal finds no area, once per change of that state or of the chosen map.
     */
    @Test
    fun theShownMapTypeFollowsTheRuleAndLogsAKeptMapOnce() = runTest {
        val chosen = MutableStateFlow(MapType.TOPO)
        val noSignal = MutableStateFlow(false)
        val hasArea = MutableStateFlow(false)
        val lines = mutableListOf<String>()
        val shown = shownMapTypeState(chosen, noSignal, hasArea, backgroundScope, log = { lines += it })
        runCurrent()
        assertEquals(MapType.TOPO, shown.value)
        noSignal.value = true
        runCurrent()
        assertEquals(MapType.TOPO, shown.value, "no area: Topo kept")
        assertEquals(listOf("No validated network and no downloaded area: TOPO stays as chosen, from what is cached."), lines)
        hasArea.value = true
        runCurrent()
        assertEquals(MapType.TRAIL, shown.value, "an area: Trail from the downloads")
        chosen.value = MapType.TRAIL
        runCurrent()
        assertEquals(MapType.TRAIL, shown.value)
        chosen.value = MapType.STREET
        hasArea.value = false
        runCurrent()
        assertEquals(MapType.STREET, shown.value)
        noSignal.value = false
        runCurrent()
        assertEquals(MapType.STREET, shown.value)
        assertEquals(
            listOf(
                "No validated network and no downloaded area: TOPO stays as chosen, from what is cached.",
                "No validated network and no downloaded area: STREET stays as chosen, from what is cached.",
            ),
            lines,
        )
    }
}
