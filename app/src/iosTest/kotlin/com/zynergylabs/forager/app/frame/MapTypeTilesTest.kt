package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * P6b: Topo and Street as Android draws them, one raster source and one raster layer built from the tile template
 * (`ui/map/BasemapStyles.kt` `singleLayerStyleJson`), with the source's zoom limit and the "i"'s full credit; Trail is never a
 * raster here (it is loaded by its URL).
 */
class MapTypeTilesTest {
    @Test
    fun topoIsOneRasterSourceAndLayerAtZoom17() {
        val json = mapTypeRasterStyleJson(MapType.TOPO)
        assertTrue(json.contains("\"version\":8"), json)
        assertTrue(json.contains("\"type\":\"raster\""), json)
        assertTrue(json.contains("\"tiles\":[\"" + mapTypeTileTemplate(MapType.TOPO) + "\"]"), json)
        assertTrue(json.contains("\"tileSize\":256"), json)
        assertTrue(json.contains("\"maxzoom\":17"), json)
        assertTrue(json.contains("\"attribution\":\"© OpenStreetMap contributors, SRTM | © OpenTopoMap (CC-BY-SA)\""), json)
        assertTrue(json.contains("{\"id\":\"basemap\",\"type\":\"raster\",\"source\":\"basemap\"}"), json)
    }

    @Test
    fun streetIsOneRasterSourceAndLayerAtZoom19() {
        val json = mapTypeRasterStyleJson(MapType.STREET)
        assertTrue(json.contains("\"tiles\":[\"" + mapTypeTileTemplate(MapType.STREET) + "\"]"), json)
        assertTrue(json.contains("\"maxzoom\":19"), json)
        assertTrue(json.contains("\"attribution\":\"© OpenStreetMap contributors\""), json)
    }

    @Test
    fun noStyleAsksForFonts() {
        listOf(MapType.TOPO, MapType.STREET).forEach { assertFalse(mapTypeRasterStyleJson(it).contains("glyphs")) }
    }

    @Test
    fun theTemplatesAreAndroidsZxyPngsOnTwoHosts() {
        val topo = mapTypeTileTemplate(MapType.TOPO)
        val street = mapTypeTileTemplate(MapType.STREET)
        listOf(topo, street).forEach { assertTrue(it.endsWith("/{z}/{x}/{y}.png"), it) }
        assertEquals(topo.removeSuffix("/{z}/{x}/{y}.png"), mapTypeTileHost(MapType.TOPO))
        assertEquals(street.removeSuffix("/{z}/{x}/{y}.png"), mapTypeTileHost(MapType.STREET))
        assertTrue(mapTypeTileHost(MapType.TOPO) != mapTypeTileHost(MapType.STREET))
        assertTrue(mapTypeTileHost(MapType.TOPO).endsWith(".opentopomap.org"))
        assertTrue(mapTypeTileHost(MapType.STREET).endsWith(".openstreetmap.org"))
    }

    @Test
    fun trailHasNoTiles() {
        assertFailsWith<IllegalArgumentException> { mapTypeRasterStyleJson(MapType.TRAIL) }
        assertFailsWith<IllegalArgumentException> { mapTypeTileTemplate(MapType.TRAIL) }
    }
}

/** P6b: Trail Map's fallback (RECORD -1513 on Android, `ui/map/OwnTrailFallback.kt`), its words and when it acts. */
class TrailFallbackTest {
    @Test
    fun aFailedTrailStyleOnlineFallsBackOnceAndSaysSo() {
        val log = mutableListOf<String>()
        val f = TrailFallback { log += it }
        assertFalse(f.fellBack.value)
        assertTrue(f.onStyleLoadFailed(trailOnline = true, message = "no route"))
        assertTrue(f.fellBack.value)
        assertFalse(f.onStyleLoadFailed(trailOnline = true, message = "again"))
        assertEquals(
            listOf("Trail Map style failed to load (no route); drawing OpenStreetMap's raster until the connection returns or the app restarts."),
            log,
        )
    }

    @Test
    fun aFailedRasterOrOfflineStyleNeverFallsBack() {
        val log = mutableListOf<String>()
        val f = TrailFallback { log += it }
        assertFalse(f.onStyleLoadFailed(trailOnline = false, message = "x"))
        assertFalse(f.fellBack.value)
        assertEquals(emptyList(), log)
    }

    @Test
    fun theSignalReturningTriesTrailAgainOnlyAfterAFallback() {
        val log = mutableListOf<String>()
        val f = TrailFallback { log += it }
        f.onSignalReturned()
        assertEquals(emptyList(), log)
        f.onStyleLoadFailed(trailOnline = true, message = "m")
        f.onSignalReturned()
        assertFalse(f.fellBack.value)
        assertEquals("Connection back: trying Forager Trail Map again.", log.last())
    }
}
