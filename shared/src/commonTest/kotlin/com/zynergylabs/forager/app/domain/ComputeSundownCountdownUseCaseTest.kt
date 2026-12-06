package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.SundownCountdown
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test

// Forager's app/src/test/.../domain/ComputeSundownCountdownUseCaseTest.kt at 5ab4ed49f, copied to commonTest (dispatch 2026-12-05-step2-alerts-ios;
// RECORD -326): kotlin.test in place of JUnit 4's Assert (the message moved last), and names without commas, which
// Kotlin/Native refuses (shared/test-map.tsv pairs them). Nothing else changed unless a note below says so.

/**
 * Reference sunsets are the same Open-Meteo values `SunCrossingTest` uses, fetched 2026-09-11.
 * This class does not re-test the solar search; it tests the states built on top of it, and in
 * particular the ones that must never render as a blank or a zero.
 */
class ComputeSundownCountdownUseCaseTest {

    private val computeSundownCountdown = ComputeSundownCountdownUseCase()

    private val london = LatLng(51.5074, -0.1278)
    private val londonSunset = 1789237318000L // 2026-09-12, Open-Meteo
    private val tromso = LatLng(69.6492, 18.9553)

    private val oneHour = 60 * 60 * 1000L

    @Test
    fun `reports sunset a turnaround an hour earlier and a dusk after sunset`() {
        val now = londonSunset - 3 * oneHour
        val state = computeSundownCountdown(now, london, fixAtEpochMillis = now, darknessMarginMillis = oneHour)

        val known = state as SundownCountdown.Known
        assertEquals(londonSunset.toDouble(), known.sunsetAtEpochMillis.toDouble(), 60_000.0, "sunset")
        assertEquals(
            known.sunsetAtEpochMillis - oneHour, known.turnaroundAtEpochMillis,
        , "turnaround is sunset minus the margin")
        // Relative to the sunset this class computed, not to the Open-Meteo fixture: the two
        // agree to within seconds, and asserting against the fixture would be asserting that the
        // bisection reproduces another implementation exactly, which is not the claim.
        assertEquals(known.turnaroundAtEpochMillis - now, known.millisUntilTurnaround)
        assertEquals(known.sunsetAtEpochMillis - now, known.millisUntilSunset)
        assertEquals(2 * oneHour.toDouble(), known.millisUntilTurnaround.toDouble(), 60_000.0, "about two hours to turnaround")
        assertEquals(3 * oneHour.toDouble(), known.millisUntilSunset.toDouble(), 60_000.0, "about three hours to sunset")
        assertNotNull(known.civilDuskAtEpochMillis, "London in September reaches civil dusk")
        assertTrue(known.civilDuskAtEpochMillis!! > known.sunsetAtEpochMillis, "civil dusk follows sunset")
    }

    @Test
    fun `past the turnaround the countdown goes negative rather than clamping to zero`() {
        // A clamp would render as "0 minutes left" forever, which reads as a deadline being met
        // rather than missed. The sign is the information.
        val now = londonSunset - 30 * 60 * 1000L
        val known = computeSundownCountdown(now, london, now, oneHour) as SundownCountdown.Known

        assertTrue(known.isPastTurnaround, "turnaround has passed")
        assertTrue(!known.isPastSunset, "sunset has not")
        assertEquals(-30 * 60 * 1000.0, known.millisUntilTurnaround.toDouble(), 60_000.0, "about half an hour past turnaround")
        assertEquals(30 * 60 * 1000.0, known.millisUntilSunset.toDouble(), 60_000.0, "about half an hour before sunset")
    }

    @Test
    fun `after sunset it reports the next one rather than a negative day`() {
        val now = londonSunset + 5 * 60 * 1000L
        val known = computeSundownCountdown(now, london, now, oneHour) as SundownCountdown.Known
        assertTrue(
            known.millisUntilSunset > 0,
        , "the reported sunset must be ahead of now, not the one just missed")
    }

    @Test
    fun `no position yet is its own state not a zeroed countdown`() {
        val state = computeSundownCountdown(londonSunset, position = null, fixAtEpochMillis = null, darknessMarginMillis = oneHour)
        assertEquals(SundownCountdown.NoPositionYet, state)
    }

    @Test
    fun `polar day and polar night are told apart not merged`() {
        val midsummerNoon = utcMillis(2026, 6, 21, 12)
        assertEquals(
            SundownCountdown.SunDoesNotSet,
            computeSundownCountdown(midsummerNoon, tromso, midsummerNoon, oneHour),
        , "Tromso at midsummer: the sun does not set")
        val midwinterNoon = utcMillis(2026, 12, 21, 12)
        assertEquals(
            SundownCountdown.SunStaysDown,
            computeSundownCountdown(midwinterNoon, tromso, midwinterNoon, oneHour),
        , "Tromso in polar night: the sun stays down")
    }

    @Test
    fun `the fix age is carried and a missing fix time does not fabricate one`() {
        val now = londonSunset - 2 * oneHour
        val staleBy = 7 * 60 * 1000L
        val known = computeSundownCountdown(now, london, now - staleBy, oneHour) as SundownCountdown.Known
        assertEquals(staleBy, known.fixAgeMillis, "age of the fix used")

        val withoutFixTime = computeSundownCountdown(now, london, null, oneHour) as SundownCountdown.Known
        assertEquals(0L, withoutFixTime.fixAgeMillis, "no fix time means no claimed age")
    }

    @Test
    fun `a fix timestamped in the future reports zero age rather than a negative one`() {
        val now = londonSunset - 2 * oneHour
        val known = computeSundownCountdown(now, london, now + 60_000L, oneHour) as SundownCountdown.Known
        assertEquals(0L, known.fixAgeMillis)
    }

    @Test
    fun `a margin longer than the day leaves the turnaround in the past honestly`() {
        val now = londonSunset - 2 * oneHour
        val known = computeSundownCountdown(now, london, now, 48 * oneHour) as SundownCountdown.Known
        assertTrue(known.isPastTurnaround, "an absurd margin reads as already past, not as an error")
        assertTrue(known.millisUntilSunset > 0, "sunset itself is unaffected")
    }

    @Test
    fun `zero margin puts the turnaround exactly at sunset`() {
        val now = londonSunset - 2 * oneHour
        val known = computeSundownCountdown(now, london, now, 0L) as SundownCountdown.Known
        assertEquals(known.sunsetAtEpochMillis, known.turnaroundAtEpochMillis)
    }

    @Test
    fun `civil dusk may be absent without the rest being unavailable`() {
        // 62N on 21 June: the sun sets (minimum altitude about -4.6) but never reaches -6, so
        // there is a sunset and no civil dusk. The boundary is between 60.5N and 61N on this
        // date; 60N was tried first and does reach -6, which is why the latitude is checked
        // rather than assumed. The assertion is that this degrades to a missing second marker,
        // not to a missing countdown.
        val farNorth = LatLng(62.0, -1.0)
        val midJune = utcMillis(2026, 6, 21, 12)
        val state = computeSundownCountdown(midJune, farNorth, midJune, oneHour)
        val known = state as SundownCountdown.Known
        assertNull(known.civilDuskAtEpochMillis, "no civil dusk at 62N in midsummer")
        assertTrue(known.sunsetAtEpochMillis > midJune, "but sunset is still known")
    }

    // java.time's LocalDateTime.of(...).toInstant(ZoneOffset.UTC) replaced by the epoch helper already used by the
    // CivilTwilightTest copy (EpochMillis.kt), the one change to this file beyond the header's.
    private fun utcMillis(year: Int, month: Int, day: Int, hour: Int): Long = utcEpochMillis(year, month, day, hour)
}
