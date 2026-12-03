package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/*
 * The epoch helper's own check (dispatch 2026-12-02-shared-third-piece-build-ios). Each expected value is the instant
 * java.time gives for the same UTC date and time, written out here as a literal; none is produced by this helper.
 */
class EpochMillisTest {

    @Test
    fun `the first day of 2000 at midnight`() {
        assertEquals(10957L, daysFromCivil(2000, 1, 1))
        assertEquals(946_684_800_000L, utcEpochMillis(2000, 1, 1))
    }

    @Test
    fun `a leap day at noon`() {
        assertEquals(1_709_208_000_000L, utcEpochMillis(2024, 2, 29, 12))
        // The day after a leap day is one day later, not two.
        assertEquals(utcEpochMillis(2024, 2, 29) + 86_400_000L, utcEpochMillis(2024, 3, 1))
    }

    @Test
    fun `dates before 1970 are negative`() {
        assertEquals(-1L, daysFromCivil(1969, 12, 31))
        assertEquals(-86_400_000L, utcEpochMillis(1969, 12, 31))
        // The pre-1970 instant CivilTwilightTest uses.
        assertEquals(-16_718_400_000L, utcEpochMillis(1969, 6, 21, 12))
    }

    @Test
    fun `hours and minutes add within the day`() {
        assertEquals(1_782_000_000_000L, utcEpochMillis(2026, 6, 21))
        assertEquals(1_782_000_000_000L + 23 * 3_600_000L + 59 * 60_000L, utcEpochMillis(2026, 6, 21, 23, 59))
    }
}
