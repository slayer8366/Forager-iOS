package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.net.FakeNetworkSignal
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
        // Android's 5 s and 30 s written out, so a wrong constant turns this red too.
        fake.set(false)
        advanceTimeBy(4_999)
        runCurrent()
        assertFalse(state.value, "no signal before 5 s")
        advanceTimeBy(1)
        runCurrent()
        assertTrue(state.value, "no signal at 5 s")
        fake.set(true)
        advanceTimeBy(29_999)
        runCurrent()
        assertTrue(state.value, "signal back before 30 s")
        advanceTimeBy(1)
        runCurrent()
        assertFalse(state.value, "signal back at 30 s")
        assertEquals(
            listOf(
                "Validated network (30 s, or at start): maps draw the chosen map type.",
                "No validated network (5 s): Street and Topo maps draw Forager Trail Map from the downloaded areas, if any.",
                "Validated network (30 s, or at start): maps draw the chosen map type.",
            ),
            lines,
        )
        assertEquals(1, returns, "a return after the loss only, not the first report (app 50881062816's reading)")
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

    /**
     * P6c's wiring (MapFrameSlots.drawsFromDownloads): true exactly while the rule draws from the downloads, a fallen-back Trail
     * included (Android's Amendment 3), so P6b's drawnMapType draws Trail from the store and not Street's raster.
     */
    @Test
    fun drawsFromDownloadsFollowsTheRuleAndAFallenBackTrail() = runTest {
        val chosen = MutableStateFlow(MapType.STREET)
        val noSignal = MutableStateFlow(false)
        val hasArea = MutableStateFlow(true)
        val trailDraws = MutableStateFlow(true)
        val draws = drawsFromDownloadsState(chosen, noSignal, hasArea, backgroundScope, trailDraws)
        runCurrent()
        assertFalse(draws.value, "with signal")
        noSignal.value = true
        runCurrent()
        assertTrue(draws.value, "Street, no signal, an area")
        hasArea.value = false
        runCurrent()
        assertFalse(draws.value, "no area")
        hasArea.value = true
        chosen.value = MapType.TRAIL
        runCurrent()
        assertFalse(draws.value, "Trail drawing itself")
        trailDraws.value = false
        runCurrent()
        assertTrue(draws.value, "Trail fallen back, no signal, an area: from the downloads")
        noSignal.value = false
        runCurrent()
        assertFalse(draws.value, "signal back")
    }

    /**
     * No retry of a failed Trail without a loss first. On iOS the first nw_path_monitor report arrives asynchronously, so it
     * can land after a Trail style has already failed; Android's first value comes before any style can fail
     * (AndroidNetworkSignal.kt:38), so its retry at start is always a no-op. A first "signal" report is not a return.
     */
    @Test
    fun aFirstSignalReportAfterAFallbackDoesNotRetry() = runTest {
        val lines = mutableListOf<String>()
        val fallback = TrailFallback { lines += it }
        assertTrue(fallback.onStyleLoadFailed(trailOnline = true, message = "test"))
        val fake = FakeNetworkSignal(validated = true)
        noSignalState(fake, backgroundScope, log = {}, onSignalReturned = fallback::onSignalReturned)
        runCurrent()
        assertTrue(fallback.fellBack.value, "the first signal report retried the failed Trail")
        assertFalse(lines.any { it.startsWith("Connection back") }, "a retry line with no loss: $lines")
    }

    /** A loss, then the signal back for 30 s: the failed Trail is retried, with Android's line. */
    @Test
    fun aLossThenAReturnRetriesTheFailedTrail() = runTest {
        val lines = mutableListOf<String>()
        val fallback = TrailFallback { lines += it }
        val fake = FakeNetworkSignal(validated = true)
        noSignalState(fake, backgroundScope, log = {}, onSignalReturned = fallback::onSignalReturned)
        runCurrent()
        fallback.onStyleLoadFailed(trailOnline = true, message = "test")
        fake.set(false)
        advanceTimeBy(5_000)
        runCurrent()
        assertTrue(fallback.fellBack.value)
        fake.set(true)
        advanceTimeBy(30_000)
        runCurrent()
        assertFalse(fallback.fellBack.value, "the return after a loss did not retry the failed Trail")
        assertEquals("Connection back: trying Forager Trail Map again.", lines.last())
    }
}
