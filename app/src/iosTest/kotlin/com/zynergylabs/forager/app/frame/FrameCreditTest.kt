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
