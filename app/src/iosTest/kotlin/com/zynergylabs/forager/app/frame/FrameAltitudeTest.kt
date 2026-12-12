package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.SeaLevelConverter
import com.zynergylabs.forager.app.domain.SeaLevelHeight
import com.zynergylabs.forager.app.journal.DistanceUnit
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The strip's altitude by Android's no-barometer rule (`AvailabilityUiState.kt:467`, `LiveHeight.kt:38`, `:73`): each fix's
 * sea-level height when the converter knows it; the fix's own height when it cannot convert; none when the fix has no height.
 * Shown as `formatWholeLength` (`UnitSystem.kt:82`): whole metres or whole feet.
 */
class FrameAltitudeTest {
    private fun fix(altitude: Double?) = LocationFix.Update(lat = 0.004, lng = 0.0018, altitude = altitude, accuracyMeters = 5f, timestampEpochMillis = 0L, provider = FixProvider.CORE_LOCATION)

    @Test
    fun aKnownSeaLevelHeightIsShown() = runTest {
        val converter = SeaLevelConverter { _, _, raw -> if (raw == null) SeaLevelHeight.NoHeight else SeaLevelHeight.Known(raw + 21.6, 21.6) }
        assertEquals(121.6, frameAltitudeMeters(fix(100.0), converter)!!, 1e-9)
    }

    @Test
    fun withNoHeightInTheFixNothingIsShown() = runTest {
        assertNull(frameAltitudeMeters(fix(null)) { _, _, _ -> SeaLevelHeight.NoHeight })
    }

    @Test
    fun aPhoneThatCannotConvertShowsTheFixsOwnHeightAsAndroidDoes() = runTest {
        assertEquals(100.0, frameAltitudeMeters(fix(100.0)) { _, _, _ -> SeaLevelHeight.Unsupported })
    }

    @Test
    fun wholeFeetOrWholeMetresByTheRegion() {
        assertEquals("328 ft", altitudeText(100.0, DistanceUnit.MILES))
        assertEquals("100 m", altitudeText(100.0, DistanceUnit.KILOMETERS))
        assertEquals("-3 ft", altitudeText(-1.0, DistanceUnit.MILES))
    }
}
