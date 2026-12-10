package com.zynergylabs.forager.app.location

import com.zynergylabs.forager.app.domain.SeaLevelHeight
import com.zynergylabs.forager.app.location.IosLocationTracker.Companion.toUpdate
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The strip's sea-level height from Core Location's own (dispatch: the strip's altitude, the small version; pre-build
 * `docs/audits/2026-12-10-strip-altitude-ios.md`): a reading carries `CLLocation.altitude` beside the ellipsoid height under
 * the same vertical-accuracy rule; each reading that becomes a fix records the geoid's depth there; the converter answers
 * sea level for a raw height. The fix's stored height stays the ellipsoid's. Synthetic place 0, 0.
 */
class IosSeaLevelTest {
    @AfterTest
    fun forget() = IosSeaLevel.reset()

    @Test
    fun aReadingCarriesTheSeaLevelHeightUnderTheSameRule() {
        val valid = location(10.0, verticalAccuracy = 3.0, altitude = 130.0, ellipsoidalAltitude = 100.0, lat = 0.0, lng = 0.0).toCoreLocationReading()!!
        assertEquals(130.0, valid.seaLevelAltitudeMeters)
        assertEquals(100.0, valid.altitudeMeters)
        val invalid = location(10.0, verticalAccuracy = -1.0, altitude = 130.0, ellipsoidalAltitude = 100.0, lat = 0.0, lng = 0.0).toCoreLocationReading()!!
        assertNull(invalid.seaLevelAltitudeMeters, "a sea-level height with an invalid vertical accuracy")
    }

    @Test
    fun aFixKeepsTheEllipsoidHeightAndTheConverterGivesSeaLevel() = runTest {
        val reading = location(10.0, verticalAccuracy = 3.0, altitude = 130.0, ellipsoidalAltitude = 100.0, lat = 0.0, lng = 0.0).toCoreLocationReading()!!
        val update = reading.toUpdate()!!
        assertEquals(100.0, update.altitude, "the stored height is not the ellipsoid's")
        assertEquals(SeaLevelHeight.Known(130.0, 30.0), IosSeaLevelConverter.seaLevel(0.0, 0.0, 100.0))
        assertEquals(SeaLevelHeight.NoHeight, IosSeaLevelConverter.seaLevel(0.0, 0.0, null))
    }

    @Test
    fun beforeAnyReadingCarriedBothHeightsItCannotConvert() = runTest {
        assertEquals(SeaLevelHeight.Unsupported, IosSeaLevelConverter.seaLevel(0.0, 0.0, 100.0))
        location(10.0, verticalAccuracy = -1.0, altitude = 130.0, ellipsoidalAltitude = 100.0, lat = 0.0, lng = 0.0).toCoreLocationReading()!!.toUpdate()
        assertEquals(SeaLevelHeight.Unsupported, IosSeaLevelConverter.seaLevel(0.0, 0.0, 100.0), "a reading with no valid heights taught it a depth")
    }
}
