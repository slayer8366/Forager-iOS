package com.zynergylabs.forager.app.waypoint

import com.zynergylabs.forager.app.domain.model.WaypointDesignation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import platform.Foundation.NSTimeZone
import platform.Foundation.timeZoneWithName

/**
 * The automatic waypoints' names on Android's own vectors (Forager pre-main 88cea1aa5,
 * `app/src/test/java/com/zynergylabs/forager/app/domain/AutoWaypointNameTest.kt:16-42`), word for word, and their characters:
 * " · " is U+0020 U+00B7 U+0020, every other space U+0020 (the backup carries the name as text, -245). And a waypoint's id in
 * Android's form.
 */
class IosAutoWaypointNameTest {
    /** 2026-09-05T09:41:00Z. */
    private val start = 1_788_601_260_000L
    private val utc = checkNotNull(NSTimeZone.timeZoneWithName("UTC"))

    @Test
    fun originReadsStartWithTheLocalDateAndTime() {
        assertEquals("Start · Sep 5, 2026, 9:41 AM", autoWaypointName(WaypointDesignation.ORIGIN, start, utc, is24HourClock = false))
    }

    @Test
    fun endReadsEndEightyOneMinutesLater() {
        assertEquals("End · Sep 5, 2026, 11:02 AM", autoWaypointName(WaypointDesignation.END, start + 81L * 60L * 1_000L, utc, is24HourClock = false))
    }

    @Test
    fun theTimeIsWrittenInTheGivenZone() {
        val pacific = checkNotNull(NSTimeZone.timeZoneWithName("America/Los_Angeles"))
        assertEquals("Start · Sep 5, 2026, 2:41 AM", autoWaypointName(WaypointDesignation.ORIGIN, start, pacific, is24HourClock = false))
    }

    @Test
    fun onA24HourPhoneTheTimeIsIn24HourForm() {
        assertEquals("Start · Sep 5, 2026, 09:41", autoWaypointName(WaypointDesignation.ORIGIN, start, utc, is24HourClock = true))
        assertEquals("End · Sep 5, 2026, 11:02", autoWaypointName(WaypointDesignation.END, start + 81L * 60L * 1_000L, utc, is24HourClock = true))
    }

    @Test
    fun theCharactersAreAndroidsByteForByte() {
        val name = autoWaypointName(WaypointDesignation.ORIGIN, start, utc, is24HourClock = false)
        val codes = name.map { it.code }
        assertEquals(listOf(0x20, 0xB7, 0x20), codes.subList(5, 8), "the dot and its spaces: ${codes.map { it.toString(16) }}")
        assertTrue(name.all { it.code < 0x80 || it.code == 0xB7 }, "only ASCII beside the dot (no narrow no-break space): ${codes.map { it.toString(16) }}")
    }

    @Test
    fun aWaypointIdIsALowercaseUuid() {
        val id = newWaypointId()
        assertTrue(Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$").matches(id), id)
    }
}
