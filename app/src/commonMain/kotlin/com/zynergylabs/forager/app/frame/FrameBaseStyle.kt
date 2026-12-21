package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import com.zynergylabs.forager.app.map.TRAIL_STYLE_PATH
import com.zynergylabs.forager.app.map.tileServerUrl
import org.maplibre.compose.style.BaseStyle

/**
 * The frame's base-style seam (P2, RECORD -390; P6 draws downloaded areas through it, as Android loads its offline style
 * by URL, `BasemapStyles.kt` `mapStyleSourceFor`): A2-2's local style, or, when [fromServer], the map type [drawn]: Trail Map
 * from the tile server by its address, or Topo's or Street's raster style ([mapTypeRasterStyleJson]).
 * [MapFrameSlots.baseStyleFromServer] chooses, by [frameServerStyleOn].
 */
internal fun frameBaseStyle(fromServer: Boolean, drawn: MapType = MapType.TRAIL): BaseStyle = when {
    !fromServer -> BaseStyle.Json(A2_LOCAL_STYLE_JSON)
    drawn == MapType.TRAIL -> serverStyle()
    else -> BaseStyle.Json(mapTypeRasterStyleJson(if (drawn == MapType.TOPO) MapType.STREET else MapType.TOPO))
}

// The one BaseStyle.Uri call site the owner allowed (RECORD -390), by this file's name and this line's whole text, once:
// tools/network-tripwire.py refuses a second copy anywhere.
private fun serverStyle(): BaseStyle = BaseStyle.Uri(tileServerUrl(TRAIL_STYLE_PATH))

/**
 * P6b (the owner, 2026-12-20: "When the address comes (Recommended)"): the one condition that turns the product's map to the
 * tile server's styles. [isPlaceholder] is the build's generated `TILE_SERVER_IS_PLACEHOLDER` (app/build.gradle.kts): while
 * the build carries the placeholder base the product keeps today's style; once the owner's address is set it turns on with no
 * other change. [debugAsked] is the `frame-server-style` argument in a debug build, for the tests.
 */
internal fun frameServerStyleOn(isPlaceholder: Boolean, debugAsked: Boolean): Boolean = !isPlaceholder || debugAsked

/**
 * The Layers row (the owner, 2026-12-20: "Wait with Trail (Recommended)"): shown only with the server's styles, so all three
 * types turn on together, and only once a choice is installed.
 */
internal fun layersRowShown(fromServer: Boolean, hasChoice: Boolean): Boolean = fromServer && hasChoice
