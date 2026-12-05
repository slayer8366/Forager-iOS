package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.FixProvider
import com.zynergylabs.forager.app.domain.LOST_AFTER_MILLIS
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.STALE_AFTER_MILLIS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The dot's look, Android's `shownPosition` rule (`ShownPosition.kt`) over `:shared`'s `fixFreshness`: a fix that may act
 * is shown precise while not lost (dimmed once stale); a coarse fix only when there is no precise one not lost; otherwise
 * the newest of either, as last known; nothing with no fix. No coordinates: the rule never reads them.
 */
class ShownFramePositionTest {
    private val now = 10_000_000L

    private fun fix(ageMillis: Long, provider: FixProvider) =
        LocationFix.Update(lat = 0.0, lng = 0.0, altitude = null, accuracyMeters = 5f, timestampEpochMillis = now - ageMillis, provider = provider)

    @Test
    fun noFixShowsNothing() = assertNull(shownFramePosition(null, null, now))

    @Test
    fun aFreshPreciseFixIsPrecise() =
        assertEquals(FramePositionLook.PRECISE, shownFramePosition(fix(1_000, FixProvider.CORE_LOCATION), null, now)?.look)

    @Test
    fun aStalePreciseFixIsDimmedNotReplaced() {
        val coarse = fix(0, FixProvider.CORE_LOCATION_COARSE)
        val shown = shownFramePosition(fix(STALE_AFTER_MILLIS, FixProvider.CORE_LOCATION), coarse, now)
        assertEquals(FramePositionLook.STALE, shown?.look)
    }

    @Test
    fun aCoarseFixIsApproximateWhenThePreciseOneIsLost() {
        val coarse = fix(1_000, FixProvider.CORE_LOCATION_COARSE)
        val shown = shownFramePosition(fix(LOST_AFTER_MILLIS, FixProvider.CORE_LOCATION), coarse, now)
        assertEquals(FramePositionLook.APPROXIMATE, shown?.look)
        assertEquals(coarse, shown?.fix)
    }

    @Test
    fun bothLostShowsTheNewestAsLastKnown() {
        val older = fix(LOST_AFTER_MILLIS + 5_000, FixProvider.CORE_LOCATION)
        val newer = fix(LOST_AFTER_MILLIS + 1_000, FixProvider.CORE_LOCATION_COARSE)
        val shown = shownFramePosition(older, newer, now)
        assertEquals(FramePositionLook.LAST_KNOWN, shown?.look)
        assertEquals(newer, shown?.fix)
    }

    @Test
    fun theNextChangeIsWhenTheNearestFixTurnsStaleOrLost() {
        assertEquals(STALE_AFTER_MILLIS - 1_000, millisUntilFramePositionChanges(fix(1_000, FixProvider.CORE_LOCATION), null, now))
        assertEquals(LOST_AFTER_MILLIS - STALE_AFTER_MILLIS, millisUntilFramePositionChanges(fix(STALE_AFTER_MILLIS, FixProvider.CORE_LOCATION), null, now))
        assertNull(millisUntilFramePositionChanges(fix(LOST_AFTER_MILLIS, FixProvider.CORE_LOCATION), null, now))
    }

    @Test
    fun fixesSortIntoPreciseAndApproximateByTheProvider() {
        val precise = fix(0, FixProvider.CORE_LOCATION)
        val coarse = fix(0, FixProvider.CORE_LOCATION_COARSE)
        val held = FrameFixes().with(precise).with(coarse)
        assertEquals(precise, held.precise)
        assertEquals(coarse, held.approximate)
    }
}
