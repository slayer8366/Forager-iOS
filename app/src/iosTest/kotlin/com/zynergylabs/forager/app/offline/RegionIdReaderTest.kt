package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.map.IOException
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/**
 * The region id reader (the owner: "Read it carefully (Recommended)"): MapLibre Compose 0.20.0's `OfflinePack.toString()`
 * format ("OfflinePack(regionId=<id>, definition=<...>)", OfflinePack.kt:52), its hash cross-check, and a fuzz over ids and
 * damaged texts. The real packs are pinned by OfflineStoreUITests (the ids read equal the rows' and survive a relaunch).
 */
class RegionIdReaderTest {
    private val definition = "TilePyramid(styleUrl=https://tiles.example/style.json, bounds=BoundingBox(...), pixelRatio=2.0)"

    private fun text(id: Long) = "OfflinePack(regionId=$id, definition=$definition)"

    @Test
    fun theIdIsReadWhenItsHashAgrees() {
        assertEquals(1L, readRegionId(text(1), 1L.hashCode()))
        assertEquals(Long.MAX_VALUE, readRegionId(text(Long.MAX_VALUE), Long.MAX_VALUE.hashCode()))
        assertEquals(-7L, readRegionId(text(-7), (-7L).hashCode()))
    }

    @Test
    fun aNumberThatDisagreesWithTheHashIsRefused() {
        assertFailsWith<IOException> { readRegionId(text(7), 8L.hashCode()) }
    }

    @Test
    fun aTextInAnotherFormatIsRefused() {
        val refused = listOf(
            "",
            "OfflinePack(regionId=, definition=x)",
            "OfflinePack(id=5, definition=x)",
            "OfflinePack(definition=x, regionId=5)",
            "OfflinePack(regionId=5 , definition=x)",
            "OfflinePack(regionId= 5, definition=x)",
            "OfflinePack(regionId=5)",
            "Pack(regionId=5, definition=x)",
            " OfflinePack(regionId=5, definition=x)",
            "OfflinePack(regionId=5x, definition=x)",
            "OfflinePack(regionId=99999999999999999999, definition=x)",
            "OfflinePack(regionId=1e3, definition=x)",
        )
        refused.forEach { assertFailsWith<IOException>(it) { readRegionId(it, 5L.hashCode()) } }
    }

    @Test
    fun aRegionIdInsideTheDefinitionIsNotRead() {
        assertFailsWith<IOException> { readRegionId("OfflinePack(definition=Shape(regionId=5, x), id=1)", 5L.hashCode()) }
    }

    @Test
    fun noMessageQuotesTheText() {
        listOf(text(7) to 8L.hashCode(), "x$definition" to 0).forEach { (t, h) ->
            val e = assertFailsWith<IOException> { readRegionId(t, h) }
            assertFalse(e.message.orEmpty().contains("tiles.example"), "a message quoted the text")
        }
    }

    @Test
    fun fuzzEveryIdRoundTripsAndAWrongHashIsRefused() {
        val random = Random(20261218)
        repeat(5_000) {
            val id = when (it % 4) {
                0 -> random.nextLong(0, 1_000)
                1 -> random.nextLong(0, Int.MAX_VALUE.toLong())
                2 -> random.nextLong()
                else -> random.nextLong(Long.MIN_VALUE, 0)
            }
            assertEquals(id, readRegionId(text(id), id.hashCode()))
            val other = id + 1 + random.nextLong(0, 1_000)
            if (other.hashCode() != id.hashCode()) {
                assertFailsWith<IOException> { readRegionId(text(id), other.hashCode()) }
            }
        }
    }
}
