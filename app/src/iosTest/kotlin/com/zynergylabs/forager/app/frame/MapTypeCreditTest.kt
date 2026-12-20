package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * P6b with P6a (the planner, 2026-12-20: follow Android, -363): the credit follows the map type drawn (the stand-in, Trail's
 * fallback and the downloads included), in Android's words (pre-main 6e3ffd0b6: `ui/map/BasemapStyles.kt:335-340`
 * `mapAttributionFor`; `ui/map/Basemap.kt:167`; `ui/map/street/StreetMap.kt:25`; `map/OfflineStyle.kt:28`), and never fades
 * while Street's tiles are drawn (`ui/map/MapCreditStrip.kt:33-35`, `:80-88` `drawsNeverFadingCredit`; `StreetMap.kt:46`).
 */
class MapTypeCreditTest {
    @Test
    fun eachDrawnTypeHasAndroidsWords() {
        assertEquals("Protomaps © OpenStreetMap", mapCreditFor(serverStyleDrawn = true, drawn = MapType.TRAIL))
        assertEquals("© OpenStreetMap, SRTM, OpenTopoMap (CC-BY-SA)", mapCreditFor(serverStyleDrawn = true, drawn = MapType.TOPO))
        assertEquals("© OpenStreetMap contributors", mapCreditFor(serverStyleDrawn = true, drawn = MapType.STREET))
        MapType.entries.forEach { assertNull(mapCreditFor(serverStyleDrawn = false, drawn = it)) }
    }

    @Test
    fun theWordsFollowWhatIsDrawnNotWhatIsChosen() {
        // Trail failed: Street's raster stands in, so Street's credit (Android: rasterDrawn().attribution).
        val standIn = drawnMapType(MapType.TRAIL, MapType.TRAIL, trailFellBack = true)
        assertEquals("© OpenStreetMap contributors", mapCreditFor(true, standIn))
        // From the downloads (Android: the offline style's credit), whatever was chosen.
        val fromDownloads = drawnMapType(MapType.TOPO, MapType.TRAIL, trailFellBack = true, fromDownloads = true)
        assertEquals("Protomaps © OpenStreetMap", mapCreditFor(true, fromDownloads))
    }

    @Test
    fun itNeverFadesWhileStreetsTilesAreDrawnTheStandInIncluded() {
        assertTrue(mapCreditNeverFades(serverStyleDrawn = true, drawn = MapType.STREET))
        assertTrue(mapCreditNeverFades(true, drawnMapType(MapType.TRAIL, MapType.TRAIL, trailFellBack = true)))
        assertFalse(mapCreditNeverFades(true, MapType.TRAIL))
        assertFalse(mapCreditNeverFades(true, MapType.TOPO))
        // From the downloads it is Trail from the store, never Street's tiles (Android: never offline).
        assertFalse(mapCreditNeverFades(true, drawnMapType(MapType.TRAIL, MapType.TRAIL, trailFellBack = true, fromDownloads = true)))
        MapType.entries.forEach { assertFalse(mapCreditNeverFades(serverStyleDrawn = false, drawn = it)) }
        // So the pill stays after its time and after a pan.
        assertTrue(mapCreditShown(neverFades = mapCreditNeverFades(true, MapType.STREET), timedOut = true, gesturesSinceShowing = 3))
    }

    @Test
    fun theCreditsListIsTheDrawnSourcesAttribution() {
        assertEquals(TRAIL_MAP_CREDIT_LINES, mapCreditLines(MapType.TRAIL))
        assertEquals(listOf("© OpenStreetMap contributors, SRTM | © OpenTopoMap (CC-BY-SA)"), mapCreditLines(MapType.TOPO).map(::creditLineText))
        assertEquals(listOf("© OpenStreetMap contributors"), mapCreditLines(MapType.STREET).map(::creditLineText))
        listOf(MapType.TOPO, MapType.STREET).forEach { t -> assertTrue(mapCreditLines(t).flatten().all { it.link == null }) }
    }
}
