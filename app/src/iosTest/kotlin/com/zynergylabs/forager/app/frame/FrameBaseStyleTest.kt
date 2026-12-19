package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.A2_LOCAL_STYLE_JSON
import com.zynergylabs.forager.app.map.TILE_SERVER_BASE
import com.zynergylabs.forager.app.map.TRAIL_STYLE_PATH
import com.zynergylabs.forager.app.map.tileServerUrl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.maplibre.compose.style.BaseStyle

/**
 * P2 (RECORD -390): the tile server's base, the URLs built from it, and the frame's base-style seam. Whether the build carries
 * exactly the placeholder is app.yml's check on the framework (the base is whatever the build was given); these tests hold
 * for any base.
 */
class FrameBaseStyleTest {
    @Test
    fun theBaseIsSchemeAndHostOnly() {
        assertTrue(Regex("^https://[a-z0-9.-]+(:[0-9]{1,5})?$").matches(TILE_SERVER_BASE), "the base is not a bare https base")
    }

    @Test
    fun aUrlIsTheBaseThenThePath() {
        assertEquals(TILE_SERVER_BASE + TRAIL_STYLE_PATH, tileServerUrl(TRAIL_STYLE_PATH))
    }

    @Test
    fun thePathCarriesNoScheme() {
        assertTrue(TRAIL_STYLE_PATH.startsWith("/"))
        assertFalse("://" in TRAIL_STYLE_PATH)
    }

    @Test
    fun theFrameDrawsTheLocalStyleUnlessAsked() {
        assertFalse(MapFrameSlots().baseStyleFromServer)
        assertEquals(BaseStyle.Json(A2_LOCAL_STYLE_JSON), frameBaseStyle(false))
    }

    @Test
    fun askedTheFrameLoadsTheServersStyleByItsUrl() {
        assertEquals(BaseStyle.Uri(tileServerUrl(TRAIL_STYLE_PATH)), frameBaseStyle(true))
    }

    @Test
    fun onlyTheArgumentInADebugBuildAsks() {
        assertFalse(frameServerStyleRequested(listOf(MAP_FRAME_ARGUMENT, PROBE_ARGUMENT)))
        // The test executable is a debug binary, so the argument acts here; a Release build ignores it.
        assertEquals(frameTestArgumentsAllowed(), frameServerStyleRequested(listOf(MAP_FRAME_ARGUMENT, SERVER_STYLE_ARGUMENT)))
        assertTrue(frameTestArgumentsAllowed())
    }
}
