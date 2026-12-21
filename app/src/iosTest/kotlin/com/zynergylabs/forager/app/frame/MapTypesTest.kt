package com.zynergylabs.forager.app.frame

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * P6b (the owner's "All three, as Android (Recommended)", 2026-12-20): the map types as Android has them (`ui/map/MapMode.kt`,
 * `ui/map/Basemap.kt`, `ui/map/street/StreetMap.kt`, `ui/map/MapLayersSheet.kt:62`, `ui/map/MapModeChips.kt:32`).
 */
class MapTypesTest {
    @Test
    fun theChipsReadAsAndroidsInChipOrder() {
        assertEquals(listOf("Trail", "Topo", "Street"), MapType.entries.map { it.chipLabel })
    }

    @Test
    fun theStoredKeysAreAndroids() {
        assertEquals(listOf("trail", "topographic", "street"), MapType.entries.map { it.storageKey })
        assertEquals("map.basemap", MAP_TYPE_STORE_KEY)
        MapType.entries.forEach { assertEquals(it, mapTypeForStoredKey(it.storageKey)) }
        assertNull(mapTypeForStoredKey("satellite"))
        assertNull(mapTypeForStoredKey("Trail"))
    }

    @Test
    fun theMapsAreNamedAsAndroidNamesThem() {
        assertEquals(listOf("Forager Trail Map", "OpenTopoMap", "OpenStreetMap"), MapType.entries.map { it.mapName })
    }

    @Test
    fun nothingStoredOpensTrailAndAnUnknownKeyOpensTopo() {
        assertEquals(MapType.TRAIL, MAP_TYPE_DEFAULT)
        assertEquals(MapType.TOPO, MAP_TYPE_FOR_UNKNOWN)
    }

    @Test
    fun eachTypeHasAndroidsZoomLimit() {
        assertEquals(18, MapType.TRAIL.maxZoom)
        assertEquals(17, MapType.TOPO.maxZoom)
        assertEquals(19, MapType.STREET.maxZoom)
    }

    @Test
    fun theLayersRowSaysTheChosenMap() {
        assertEquals("Layers: Trail map. Choose the map type.", layersButtonDescription(MapType.TRAIL))
        assertEquals("Layers: Topo map. Choose the map type.", layersButtonDescription(MapType.TOPO))
        assertEquals("Layers: Street map. Choose the map type.", layersButtonDescription(MapType.STREET))
    }

    @Test
    fun theDrawnMapIsTheShownOneUnlessTrailFellBack() {
        MapType.entries.forEach { assertEquals(it, drawnMapType(chosen = it, shown = it, trailFellBack = false)) }
        // -1513: Trail chosen and shown, its style failed: Street's raster stands in.
        assertEquals(MapType.STREET, drawnMapType(chosen = MapType.TRAIL, shown = MapType.TRAIL, trailFellBack = true))
        // A raster chosen is untouched by Trail's failure.
        assertEquals(MapType.TOPO, drawnMapType(chosen = MapType.TOPO, shown = MapType.TOPO, trailFellBack = true))
        // Trail shown for a Topo user (P6c's switch: from the downloads) is never replaced: Android's offline style never falls back.
        assertEquals(MapType.TRAIL, drawnMapType(chosen = MapType.TOPO, shown = MapType.TRAIL, trailFellBack = true))
    }

    @Test
    fun fromTheDownloadsTrailIsDrawnEvenAfterAFallback() {
        // P6c's switch (Android's drawsFromDownloads): no signal with a downloaded area draws Trail from the store, whatever
        // was chosen, and a fallen-back Trail does not stand Street in (Android's offline branch never falls back).
        assertEquals(MapType.TRAIL, drawnMapType(MapType.TRAIL, MapType.TRAIL, trailFellBack = true, fromDownloads = true))
        assertEquals(MapType.TRAIL, drawnMapType(MapType.TOPO, MapType.TRAIL, trailFellBack = false, fromDownloads = true))
        assertEquals(MapType.TRAIL, drawnMapType(MapType.STREET, MapType.TRAIL, trailFellBack = true, fromDownloads = true))
        // The default is not from the downloads.
        assertEquals(MapType.STREET, drawnMapType(MapType.TRAIL, MapType.TRAIL, trailFellBack = true))
    }

    @Test
    fun fromTheDownloadsOnlyAChosenTopoOrStreetIsGrey() {
        assertFalse(chosenMapTypeStandsAside(MapType.TRAIL, MapType.TRAIL, trailFellBack = true, fromDownloads = true))
        assertFalse(chosenMapTypeStandsAside(MapType.TRAIL, MapType.TRAIL, trailFellBack = false, fromDownloads = true))
        assertTrue(chosenMapTypeStandsAside(MapType.TOPO, MapType.TRAIL, trailFellBack = false, fromDownloads = true))
        assertTrue(chosenMapTypeStandsAside(MapType.STREET, MapType.TRAIL, trailFellBack = true, fromDownloads = true))
    }

    @Test
    fun theFrameMapTypesCarryFromTheDownloads() {
        val t = FrameMapTypes(chosen = MapType.TRAIL, shown = MapType.TRAIL, trailFellBack = true, fromDownloads = true)
        assertEquals(MapType.TRAIL, t.drawn)
        assertFalse(t.chosenStandsAside)
        assertFalse(t.trailFailureFallsBack(fromServer = true), "a failed style drawn from the downloads fell back")
        val online = FrameMapTypes(chosen = MapType.TRAIL, shown = MapType.TRAIL, trailFellBack = false, fromDownloads = false)
        assertTrue(online.trailFailureFallsBack(fromServer = true))
        assertFalse(online.trailFailureFallsBack(fromServer = false))
        assertFalse(FrameMapTypes(MapType.TOPO, MapType.TOPO, trailFellBack = false, fromDownloads = false).trailFailureFallsBack(fromServer = true))
        assertTrue(MapFrameSlots().drawsFromDownloads.value == false)
    }

    @Test
    fun theChosenChipIsGreyOnlyWhileSomethingElseIsDrawn() {
        assertFalse(chosenMapTypeStandsAside(MapType.TOPO, shown = MapType.TOPO, trailFellBack = false))
        assertTrue(chosenMapTypeStandsAside(MapType.TOPO, shown = MapType.TRAIL, trailFellBack = false))
        assertTrue(chosenMapTypeStandsAside(MapType.STREET, shown = MapType.TRAIL, trailFellBack = true))
        assertFalse(chosenMapTypeStandsAside(MapType.TRAIL, shown = MapType.TRAIL, trailFellBack = false))
        assertTrue(chosenMapTypeStandsAside(MapType.TRAIL, shown = MapType.TRAIL, trailFellBack = true))
    }
}

/** The stored choice (Android's `AvailabilityMapDisplay.kt:226-261`) over a fake key store. */
class StoredMapTypeChoiceTest {
    private class FakeStore(var value: String?) : MapTypeKeyStore {
        val writes = mutableListOf<String>()
        override fun read(): String? = value
        override fun write(key: String) {
            writes += key
            value = key
        }
    }

    @Test
    fun nothingStoredOpensOnTrailAndWritesNothing() {
        val store = FakeStore(null)
        val log = mutableListOf<String>()
        val choice = StoredMapTypeChoice(store) { log += it }
        assertEquals(MapType.TRAIL, choice.chosen.value)
        assertEquals(emptyList(), store.writes)
        assertEquals(emptyList(), log)
    }

    @Test
    fun aStoredKeyIsReadBack() {
        assertEquals(MapType.STREET, StoredMapTypeChoice(FakeStore("street")) {}.chosen.value)
        assertEquals(MapType.TOPO, StoredMapTypeChoice(FakeStore("topographic")) {}.chosen.value)
    }

    @Test
    fun anUnknownKeyOpensOnTopoStoresThatAndSaysSo() {
        val store = FakeStore("satellite")
        val log = mutableListOf<String>()
        val choice = StoredMapTypeChoice(store) { log += it }
        assertEquals(MapType.TOPO, choice.chosen.value)
        assertEquals(listOf("topographic"), store.writes)
        assertEquals(listOf("The stored basemap \"satellite\" names no map type; opening on OpenTopoMap and storing that."), log)
    }

    @Test
    fun aPickIsShownAndStored() {
        val store = FakeStore(null)
        val choice = StoredMapTypeChoice(store) {}
        choice.choose(MapType.TOPO)
        assertEquals(MapType.TOPO, choice.chosen.value)
        assertEquals(listOf("topographic"), store.writes)
        // A later process reads it back.
        assertEquals(MapType.TOPO, StoredMapTypeChoice(store) {}.chosen.value)
    }
}
