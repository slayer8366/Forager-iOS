package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/*
 * P6b (the owner's "All three, as Android (Recommended)", 2026-12-20): what each [MapType] is, as Android has it, and the
 * stored choice. Android's sources at pre-main 970abaac5: `ui/map/MapMode.kt` (chips, stored keys, the default and the
 * unknown-key replacement), `ui/map/Basemap.kt` and `ui/map/street/StreetMap.kt` (names and zoom limits),
 * `ui/map/MapLayersSheet.kt:62` (the Layers row's words), `ui/availability/AvailabilityMapDisplay.kt:226-261` (the store),
 * `ui/map/MapModeChips.kt:32-61` (the grey chip) and `ui/map/OwnTrailFallback.kt` (RECORD -1513 there: Street stands in).
 */

/** The chip's word: "Trail", "Topo", "Street" (`MapMode.label`). */
val MapType.chipLabel: String
    get() = when (this) {
        MapType.TRAIL -> "Trail"
        MapType.TOPO -> "Topo"
        MapType.STREET -> "Street"
    }

/** What the store holds for this type (`MapMode.storageKey`); never change one, or a phone's choice reads as unknown. */
val MapType.storageKey: String
    get() = when (this) {
        MapType.TRAIL -> "trail"
        MapType.TOPO -> "topographic"
        MapType.STREET -> "street"
    }

/** The map's own name (`Basemap.label`), as Android's log lines give it. */
val MapType.mapName: String
    get() = when (this) {
        MapType.TRAIL -> "Forager Trail Map"
        MapType.TOPO -> "OpenTopoMap"
        MapType.STREET -> "OpenStreetMap"
    }

/** The highest zoom the camera may reach on this map (`Basemap.maxZoom`): Trail 18 (-1289), Topo 17, Street 19. */
val MapType.maxZoom: Int
    get() = when (this) {
        MapType.TRAIL -> 18
        MapType.TOPO -> 17
        MapType.STREET -> 19
    }

/** What the map opens on with nothing stored (`MapMode.DEFAULT`): Trail. */
val MAP_TYPE_DEFAULT = MapType.TRAIL

/** Where a stored key that names no type goes, logged (`MapMode.REPLACEMENT_FOR_UNKNOWN`): Topo. */
val MAP_TYPE_FOR_UNKNOWN = MapType.TOPO

/** The store's key, Android's DataStore key (`BasemapKeyTrailStreetMigration.kt:10`). */
const val MAP_TYPE_STORE_KEY = "map.basemap"

/** The type stored as [key], or null when none is (`MapMode.forStoredKey`). */
fun mapTypeForStoredKey(key: String): MapType? = MapType.entries.firstOrNull { it.storageKey == key }

/** The Layers row's VoiceOver label (`layersButtonDescription`). */
fun layersButtonDescription(chosen: MapType): String = "Layers: ${chosen.chipLabel} map. Choose the map type."

/**
 * What the map draws: Trail from the store while P6c's switch draws from the downloads ([fromDownloads]: no signal with a
 * downloaded area, Android's `drawsFromDownloads`), whatever was chosen and even after a fallback, since Android's offline
 * branch never falls back; otherwise [shown], except that Trail chosen and shown, with its style failed to load
 * ([trailFellBack]), is drawn as Street's raster (Android's -1513 stand-in). Trail shown for another chosen type is drawn
 * from the downloads, which Android never replaces.
 */
fun drawnMapType(chosen: MapType, shown: MapType, trailFellBack: Boolean, fromDownloads: Boolean = false): MapType =
    if (fromDownloads) MapType.TRAIL else if (trailFellBack && chosen == MapType.TRAIL && shown == MapType.TRAIL) MapType.STREET else shown

/**
 * Whether the chosen chip is grey: chosen, but something else is drawn (Android's "grey = chosen, but Trail is being shown
 * instead"); from the downloads, grey for a chosen Topo or Street, not for a chosen Trail.
 */
fun chosenMapTypeStandsAside(chosen: MapType, shown: MapType, trailFellBack: Boolean, fromDownloads: Boolean = false): Boolean =
    !fromDownloads && drawnMapType(chosen, shown, trailFellBack, fromDownloads) != chosen // PLANT W3 (P6c wiring): the chip not greyed

/** Where the choice is kept: one string under [MAP_TYPE_STORE_KEY]. iOS's is UserDefaults (`UserDefaultsMapTypeChoice.kt`). */
interface MapTypeKeyStore {
    fun read(): String?
    fun write(key: String)
}

/**
 * The chosen map type over [store], read once at construction (Android's `loadBasemapPreference`): nothing stored opens on
 * [MAP_TYPE_DEFAULT] and writes nothing; a key that names no type opens on [MAP_TYPE_FOR_UNKNOWN], stores that and logs it
 * in Android's words. Every pick is stored at once. Main thread.
 */
class StoredMapTypeChoice(private val store: MapTypeKeyStore, private val log: (String) -> Unit) : MapTypeChoice {
    private val state = MutableStateFlow(initial())
    override val chosen: StateFlow<MapType> = state.asStateFlow()

    private fun initial(): MapType {
        val key = store.read() ?: return MAP_TYPE_DEFAULT
        mapTypeForStoredKey(key)?.let { return it }
        val replacement = MAP_TYPE_FOR_UNKNOWN
        log("The stored basemap \"$key\" names no map type; opening on ${replacement.mapName} and storing that.")
        store.write(replacement.storageKey)
        return replacement
    }

    override fun choose(type: MapType) {
        state.value = type
        store.write(type.storageKey)
    }
}
