package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import com.zynergylabs.forager.app.map.TRAIL_STYLE_PATH
import com.zynergylabs.forager.app.map.tileServerUrl
import org.maplibre.compose.style.BaseStyle

/**
 * The frame's base-style seam (P2, RECORD -390; P6 will draw downloaded areas through it, as Android loads its offline style
 * by URL, `BasemapStyles.kt` `mapStyleSourceFor`): A2-2's local style, or, when [fromServer], the tile server's Trail Map
 * style by its address. [MapFrameSlots.baseStyleFromServer] chooses; today it is false in every product launch.
 */
internal fun frameBaseStyle(fromServer: Boolean): BaseStyle = if (fromServer) serverStyle() else BaseStyle.Json(A2_LOCAL_STYLE_JSON)

// The one BaseStyle.Uri call site the owner allowed (RECORD -390), by this file's name and this line's whole text, once:
// tools/network-tripwire.py refuses a second copy anywhere.
private fun serverStyle(): BaseStyle = BaseStyle.Uri(tileServerUrl(TRAIL_STYLE_PATH))
