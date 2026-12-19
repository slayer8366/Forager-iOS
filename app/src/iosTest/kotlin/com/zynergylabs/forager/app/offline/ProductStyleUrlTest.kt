package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.map.TILE_SERVER_BASE
import com.zynergylabs.forager.app.map.TRAIL_STYLE_PATH
import kotlin.test.Test
import kotlin.test.assertEquals

/** P3 meets P2 (RECORD -394): a product download's style is the tile server's Trail Map style, built from P2's base at run time. */
class ProductStyleUrlTest {
    @Test
    fun theProductDownloadsAgainstTheTileServersTrailStyle() {
        assertEquals(TILE_SERVER_BASE + TRAIL_STYLE_PATH, productStyleUrl())
    }
}
