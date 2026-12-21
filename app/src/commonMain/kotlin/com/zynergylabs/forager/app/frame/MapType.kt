package com.zynergylabs.forager.app.frame

/*
 * P6's seams (the planner's, 2026-12-20; the owner's "All three, as Android (Recommended)"): the map types and the chosen
 * one. These two declarations are copied as they stand by P6c (the signal watch and the switch), which feeds
 * [MapFrameSlots.shownMapType] from the chosen type; keep them exactly as written. What each type is (its chip, its stored
 * key, its zoom limit, its tiles) is in MapTypes.kt and MapTypeTiles.kt.
 */

/** Android's three map types (`ui/map/MapMode.kt`), in chip order: Trail, Topo, Street. */
enum class MapType { TRAIL, TOPO, STREET }

/** The user's chosen map type, kept across restarts; [choose] stores a pick. */
interface MapTypeChoice {
    val chosen: kotlinx.coroutines.flow.StateFlow<MapType>
    fun choose(type: MapType)
}
