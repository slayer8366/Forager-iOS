package com.zynergylabs.forager.app.frame

/*
 * P6b: Topo's and Street's tiles, as Android draws them (`ui/map/Basemap.kt:158-174`, `ui/map/street/StreetMap.kt:19-27`,
 * `ui/map/BasemapStyles.kt` `singleLayerStyleJson`): each a raster tile service, its template written whole, drawn as one
 * raster source and one raster layer, with the service's zoom limit in the source (so MapLibre never asks for a tile the
 * service lacks) and its full credit for the "i". No style names `glyphs` (Android's dispatch 2026-10-18-04, item 1).
 *
 * The two template lines below are the owner's allowance (2026-12-20, "Allow those two, as Android (Recommended)"): the
 * network tripwire allows exactly these two lines, by this file's name and their whole text, and exactly these two strings in
 * the binary, each recorded with its Android source. Any other URL in this file, or a third template anywhere, still fails.
 * OpenStreetMap's tiles are never stored (its tile policy, Android's -1554), and OpenTopoMap's are not downloaded either:
 * only Trail Map is (P5).
 */

// Android's `ui/map/Basemap.kt:168` (OpenTopoMap).
private const val OPEN_TOPO_MAP_TILES = "https://a.tile.opentopomap.org/{z}/{x}/{y}.png"

// Android's `ui/map/street/StreetMap.kt:26` (OpenStreetMap).
private const val OPEN_STREET_MAP_TILES = "https://tile.openstreetmap.org/{z}/{x}/{y}.png"

/** The tile template of a raster [type]; Trail Map has none here (it is a vector style loaded by its URL). */
fun mapTypeTileTemplate(type: MapType): String = when (type) {
    MapType.TOPO -> OPEN_TOPO_MAP_TILES
    MapType.STREET -> OPEN_STREET_MAP_TILES
    MapType.TRAIL -> throw IllegalArgumentException("Trail Map is not a raster")
}

/** The template's scheme and host (what the UI tests' interceptor sends to the loopback server); read from the template. */
fun mapTypeTileHost(type: MapType): String = mapTypeTileTemplate(type).substringBefore("/{z}")

/** The credit MapLibre's "i" lists for the source (`Basemap.fullAttribution`). */
private fun fullCredit(type: MapType): String = when (type) {
    MapType.TOPO -> "© OpenStreetMap contributors, SRTM | © OpenTopoMap (CC-BY-SA)"
    MapType.STREET -> "© OpenStreetMap contributors"
    MapType.TRAIL -> throw IllegalArgumentException("Trail Map is not a raster")
}

/** Android's source and layer id, `basemap` (`BasemapStyles.kt:447-448`). */
private const val RASTER_ID = "basemap"

/** The raster style of [type] (Topo or Street): one raster source at 256 px with its zoom limit, one raster layer. */
fun mapTypeRasterStyleJson(type: MapType): String {
    val tiles = mapTypeTileTemplate(type)
    return "{\"version\":8,\"sources\":{\"$RASTER_ID\":{\"type\":\"raster\",\"tiles\":[\"" + tiles + "\"],\"tileSize\":256," +
        "\"maxzoom\":${type.maxZoom},\"attribution\":\"${fullCredit(type)}\"}}," +
        "\"layers\":[{\"id\":\"$RASTER_ID\",\"type\":\"raster\",\"source\":\"$RASTER_ID\"}]}"
}
