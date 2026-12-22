package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.model.Region
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * P6a: the map credit's words and fade rule (Android's `MapCreditStrip.kt:53-95`) and the downloaded areas' circles
 * (`OverlayFeatures.kt:215-225`, `MapLayers.kt:219-232`).
 */
class FrameCreditTest {
    @Test
    fun theCreditIsTrailMapsWhileTheServerStyleIsDrawnAndNoneOverTheTestMap() {
        assertEquals("Protomaps © OpenStreetMap", mapCreditFor(serverStyleDrawn = true))
        assertNull(mapCreditFor(serverStyleDrawn = false))
    }

    @Test
    fun theProbesCreditRecordKeepsEachShowingItsWordsTimesAndWhyItFaded() {
        val trace = CreditTrace()
        assertEquals("none", trace.text)
        val first = trace.shown("Protomaps © OpenStreetMap", neverFades = false)
        assertTrue(Regex("""1~Protomaps © OpenStreetMap~\d+~-~-""").matches(trace.text), trace.text)
        trace.faded(first, "time")
        trace.faded(first, "pan") // a showing fades once: the first reason stays
        val street = trace.shown("© OpenStreetMap contributors", neverFades = true)
        assertEquals(1, street)
        val parts = trace.text.split("^").map { it.split("~") }
        assertEquals(2, parts.size, trace.text)
        assertEquals("time", parts[0][4], trace.text)
        assertTrue(parts[0][3].toLong() >= parts[0][2].toLong(), trace.text)
        assertEquals(listOf("2", "© OpenStreetMap contributors"), parts[1].take(2), trace.text)
        assertEquals(listOf("-", "never"), parts[1].drop(3), trace.text)
    }

    @Test
    fun itFadesAfterFiveSecondsOrAtTheFirstPanOrZoomUnlessItMustNeverFade() {
        assertEquals(5_000L, MAP_CREDIT_SHOWN_MILLIS)
        assertTrue(mapCreditShown(neverFades = false, timedOut = false, gesturesSinceShowing = 0), "faded before its time")
        assertFalse(mapCreditShown(neverFades = false, timedOut = true, gesturesSinceShowing = 0), "still shown after its 5 s")
        assertFalse(mapCreditShown(neverFades = false, timedOut = false, gesturesSinceShowing = 1), "still shown after a pan")
        assertTrue(mapCreditShown(neverFades = true, timedOut = true, gesturesSinceShowing = 3), "a credit that must never fade faded")
    }

    @Test
    fun thePillAndTheInfoButtonAreNeverBothShownAndTheInfoOnlyWithACredit() {
        for (text in listOf(TRAIL_MAP_CREDIT, null)) for (pill in listOf(true, false)) {
            val pillDrawn = text != null && pill
            assertFalse(pillDrawn && mapCreditInfoShown(text, pill), "both shown for text=$text pill=$pill")
        }
        assertTrue(mapCreditInfoShown(TRAIL_MAP_CREDIT, pillShown = false), "no way back once the credit faded")
        assertFalse(mapCreditInfoShown(null, pillShown = false), "an \"i\" with no credit")
        assertEquals("Map credits", MAP_CREDITS_LABEL)
    }

    // The owner, 2026-12-20: "As Android, links too (Recommended)": the "i" opens Trail Map v4's attributions as its style
    // declares them (map-style/forager-street-v4.json:289, :308, Forager pre-main 970abaac5), its two links live.
    @Test
    fun theCreditsListIsTheStylesAttributionsWithItsTwoLinks() {
        assertEquals(
            listOf("Protomaps © OpenStreetMap", "Heights: USGS 3DEP; NRCan MRDEM"),
            TRAIL_MAP_CREDIT_LINES.map(::creditLineText),
        )
        assertEquals(
            listOf("Protomaps" to "https://github.com/protomaps/basemaps", "OpenStreetMap" to "https://osm.org/copyright"),
            TRAIL_MAP_CREDIT_LINES.flatten().mapNotNull { part -> part.link?.let { part.text to it } },
        )
        assertEquals(
            listOf("Protomaps basemaps, opens in the browser", "OpenStreetMap copyright, opens in the browser"),
            TRAIL_MAP_CREDIT_LINES.flatten().filter { it.link != null }.map { it.linkLabel },
        )
    }

    @Test
    fun aCircleIsDrawnForEachAreaAndNoneForNoArea() {
        assertEquals(emptyList(), offlineAreasToDraw(null))
        assertEquals(emptyList(), offlineAreasToDraw(emptyList()))
        val one = Region(lat = 0.0, lng = 0.0, radiusKm = 1)
        assertEquals(listOf(one), offlineAreasToDraw(listOf(one)))
        assertEquals("{\"type\":\"FeatureCollection\",\"features\":[]}", offlineAreasGeoJson(emptyList()))
    }

    @Test
    fun anAreasCircleIsAClosedRingOfItsRadius() {
        val json = offlineAreasGeoJson(listOf(Region(lat = 0.0, lng = 0.0, radiusKm = 1), Region(lat = 10.0, lng = 10.0, radiusKm = 3)))
        assertEquals(2, Regex("\"Polygon\"").findAll(json).count())
        val first = Regex("\\[\\[\\[([^\\]]*)\\]").find(json)!!.groupValues[1].split(",").map { it.toDouble() }
        // The ring starts due north of the centre, 1 km away: 1 / 6371.0088 rad of latitude.
        assertTrue(abs(first[0]) < 1e-9, "the first point is not north of the centre: $first")
        assertTrue(abs(first[1] - 180.0 / PI / 6371.0088) < 1e-4, "the first point is not 1 km north: $first")
        val ringPoints = json.substringBefore("]]}}").substringAfter("[[").split("],[").size
        assertEquals(33, ringPoints, "not a closed 32-point ring")
    }
}
