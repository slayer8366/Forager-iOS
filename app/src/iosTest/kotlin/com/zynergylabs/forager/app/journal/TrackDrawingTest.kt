package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The row's drawing (Android's `projectTrackToBox` rules) and the sheet's height profile (Android's `heightProfileOf` rules)
 * and map data. Synthetic coordinates near 0,0. On the simulator.
 */
class TrackDrawingTest {
    private fun p(lat: Double, lng: Double, alt: Double? = null, t: Long = 0L) = TrackPoint(lat, lng, alt, 5f, t)

    @Test
    fun aNorthSouthWalkStaysTallAndThinNorthUpCentred() {
        val points = listOf(p(0.0, 0.0), p(0.01, 0.0), p(0.02, 0.005))
        val box = projectTrackToBox(points, 40f, 40f, inset = 2f)
        // The northernmost point is at the top (y = inset), the southernmost at the bottom.
        assertEquals(2f, box[2].second, 0.01f)
        assertEquals(38f, box[0].second, 0.01f)
        // One scale for both axes: the 0.005 degree east step spans a quarter of the 0.02 degree north span.
        val width = box[2].first - box[0].first
        assertEquals(36f / 4f, width, 0.05f)
        assertEquals(20f, (box[0].first + box[2].first) / 2f, 0.05f, "centred on the axis with room to spare")
    }

    @Test
    fun fewerThanTwoPointsDrawNothing() {
        assertTrue(projectTrackToBox(listOf(p(0.0, 0.0)), 40f, 40f).isEmpty())
        assertTrue(projectTrackToBox(emptyList(), 40f, 40f).isEmpty())
    }

    @Test
    fun tooFewHeightsSaysSoAndEnoughDrawsTheProfile() {
        val few = Track("t", null, 0L, 1L, (0..20).map { p(0.0, it * 0.0001, if (it < 9) 100.0 else null, it * 60_000L) })
        assertEquals(TrackProfile.TooFewHeights(9, 21), trackProfile(few))
        val enough = Track("t", null, 0L, 1L, (0..20).map { p(0.0, it * 0.0001, 100.0 + it, it * 60_000L) })
        val drawn = trackProfile(enough) as TrackProfile.Drawn
        assertEquals(21, drawn.segments.single().size)
        assertTrue(drawn.highestMeters > drawn.lowestMeters)
        assertTrue(drawn.lengthMeters > 200.0 && drawn.lengthMeters < 250.0, "about 222 m walked: ${drawn.lengthMeters}")
    }

    @Test
    fun theSheetMapsDataIsTheTracksLineItsEndsAndItsBounds() {
        val points = listOf(p(0.001, 0.002), p(0.003, 0.004))
        assertEquals(
            """{"type":"Feature","properties":{},"geometry":{"type":"LineString","coordinates":[[0.002,0.001],[0.004,0.003]]}}""",
            trackLineGeoJson(points),
        )
        assertEquals(
            """{"type":"Feature","properties":{},"geometry":{"type":"MultiPoint","coordinates":[[0.002,0.001],[0.004,0.003]]}}""",
            trackEndsGeoJson(points),
        )
        assertEquals(listOf(0.002, 0.001, 0.004, 0.003), trackBounds(points))
    }
}
