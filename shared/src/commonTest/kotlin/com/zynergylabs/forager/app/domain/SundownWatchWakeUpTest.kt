package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.domain.model.SundownCountdown
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.TrackPoint
import com.zynergylabs.forager.app.domain.model.Waypoint
import kotlinx.coroutines.runBlocking
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

// Forager's app/src/test/.../domain/SundownWatchWakeUpTest.kt at 5ab4ed49f, copied to commonTest (dispatch 2026-12-05-step2-alerts-ios;
// RECORD -326): kotlin.test in place of JUnit 4's Assert (the message moved last), and names without commas, which
// Kotlin/Native refuses (shared/test-map.tsv pairs them). Nothing else changed unless a note below says so.

/**
 * The sundown alerts' fix check and wake-up alarm (dispatch 2026-09-28-796; the owner, RECORD -797: "Yes,
 * same fix (Recommended)"): after each decision the watch asks for a wake-up at the next alert's due time
 * (heads-up, leave-by, sunset), a fix past that time asks for an evaluation at once, and the alarm arriving
 * evaluates; each alert still fires once. On a fake clock with the real countdown and decision, as
 * `SundownWatchTest`; its fakes are repeated here, not shared, for the reason that class gives.
 */
class SundownWatchWakeUpTest {

    private val minute = 60_000L
    private val hour = 60 * minute
    private val origin = Waypoint("origin", 45.0, -122.0, null, "Start", "", 0L)
    private val morning = 1_791_010_800_000L

    private class Clock(var now: Long) : CurrentTimeProvider {
        override fun nowEpochMillis() = now
    }

    private class Preferences(var enabled: Boolean = true) : SundownPreferencesRepository {
        override suspend fun getDarknessMarginMinutes() = Result.success(60)
        override suspend fun setDarknessMarginMinutes(minutes: Int) = Result.success(Unit)
        override suspend fun getAlertsEnabled() = Result.success(enabled)
        override suspend fun setAlertsEnabled(enabled: Boolean) = Result.success(Unit).also { this.enabled = enabled }
    }

    private val sunset0 = (ComputeSundownCountdownUseCase()(morning, LatLng(origin.lat, origin.lng), morning, 0L) as SundownCountdown.Known).sunsetAtEpochMillis
    private val clock = Clock(sunset0 - 6 * hour)
    private val preferences = Preferences()
    private val delivered = mutableListOf<Pair<Long, AlertKind>>()
    private val alarmCalls = mutableListOf<Pair<String, Long?>>()
    private var track: Track? = null

    private val watch = SundownWatch(
        alertDelivery = { delivered += clock.now to it.kind },
        clock = clock,
        preferences = preferences,
        readTrack = { id -> Result.success(track?.takeIf { it.id == id }) },
        readWaypoint = { id -> Result.success(origin.takeIf { it.id == id }) },
        isReturning = { false },
        errorLog = { _, _, _ -> },
        alarms = object : WakeUpAlarms {
            override fun schedule(alarm: WakeUpAlarm, atEpochMillis: Long) = true.also { assertEquals(WakeUpAlarm.SUNDOWN, alarm); alarmCalls += "schedule" to atEpochMillis }
            override fun cancel(alarm: WakeUpAlarm) {
                assertEquals(WakeUpAlarm.SUNDOWN, alarm)
                alarmCalls += "cancel" to null
            }
        },
    )

    private fun walkOut(minutes: Int): List<TrackPoint> =
        (0..minutes * 12).map { i ->
            val metres = i * 5 * 1.2f
            TrackPoint(origin.lat + metres / 111_195.0, origin.lng, null, 4f, sunset0 - 6 * hour + i * 5_000L, 1.2f, 0.5f)
        }

    private fun gpsFix(point: TrackPoint) = point.copy(timestampEpochMillis = clock.now / 1_000L * 1_000L)

    /** The times each wake-up was asked for, in order. */
    private fun scheduled() = alarmCalls.filter { it.first == "schedule" }.map { it.second!! }

    /** Sets up a measured walk and ticks once, an hour before the leave-by time. Returns (heads-up, leave-by, sunset) as the watch first scheduled them. */
    private fun walking(): Triple<TrackPoint, Long, Long> {
        val points = walkOut(20)
        track = Track("t1", null, points.first().timestampEpochMillis, null, points, originWaypointId = origin.id)
        val here = points.last()
        watch.begin("t1")
        val sunset = (ComputeSundownCountdownUseCase()(morning, LatLng(here.lat, here.lng), morning, 0L) as SundownCountdown.Known).sunsetAtEpochMillis
        clock.now = sunset - 3 * hour
        assertTrue(watch.onFix(gpsFix(here), FixProvider.GPS), "the first fix asks for an evaluation")
        runBlocking { watch.tick() }
        return Triple(here, scheduled().single(), sunset)
    }

    @Test
    fun `after a decision a wake-up is set for the heads-up's due time then the leave-by's then sunset's then cancelled`() {
        val (here, headsUpAt, sunset) = walking()
        assertTrue(headsUpAt > clock.now, "the heads-up is ahead: $headsUpAt")
        val leaveBy = headsUpAt + SUNDOWN_HEADS_UP_LEAD_MILLIS

        // Each due time reached by a fix: the fix asks, the evaluation fires that alert, and the next wake-up is set.
        for ((dueAt, expected) in listOf(headsUpAt to AlertKind.HEADS_UP, leaveBy to AlertKind.LEAVE_BY, sunset to AlertKind.SUNSET)) {
            clock.now = dueAt - 1_000L
            assertFalse(watch.onFix(gpsFix(here), FixProvider.GPS), "a second early, no ask")
            clock.now = dueAt + 1_000L
            assertTrue(watch.onFix(gpsFix(here), FixProvider.GPS), "past the due time, a fix asks")
            assertFalse(watch.onFix(gpsFix(here), FixProvider.GPS), "asked once")
            runBlocking { watch.tick() }
            assertEquals(expected, delivered.last().second)
        }
        assertEquals(listOf(AlertKind.HEADS_UP, AlertKind.LEAVE_BY, AlertKind.SUNSET), delivered.map { it.second }, "each once")
        // Each due time is worked out again at the tick that schedules it, from that tick's fix, so it moves by
        // under a second (CI, 2026-10-12: leave-by 466 ms, sunset 174 ms): within a second, as the fixes above are.
        val wakeUps = scheduled()
        assertEquals(3, wakeUps.size, "one wake-up each, for the heads-up, the leave-by and sunset: $wakeUps")
        listOf(headsUpAt, leaveBy, sunset).zip(wakeUps).forEach { (due, at) ->
            assertEquals(due.toDouble(), at.toDouble(), 1_000.0, "a wake-up at its alert's due time: $wakeUps")
        }
        assertEquals("cancel", alarmCalls.last().first, "all given: the wake-up cancelled")
    }

    @Test
    fun `the wake-up arriving at the heads-up's time fires it`() {
        val (here, headsUpAt, _) = walking()
        clock.now = headsUpAt + 2 * minute
        watch.onFix(gpsFix(here), FixProvider.GPS).let { } // keeps the walk back fresh; its answer is not what is tested
        runBlocking { watch.onAlarm() }
        assertEquals(listOf(AlertKind.HEADS_UP), delivered.map { it.second })
        // Within a second, for the reason the test above gives.
        assertEquals((headsUpAt + SUNDOWN_HEADS_UP_LEAD_MILLIS).toDouble(), scheduled().last().toDouble(), 1_000.0, "the next wake-up is the leave-by's")
    }

    @Test
    fun `alerts turned off cancel the wake-up and stopping the recording cancels it`() {
        walking()
        preferences.enabled = false
        runBlocking { watch.tick() }
        assertEquals("cancel", alarmCalls.last().first)
        preferences.enabled = true
        runBlocking { watch.tick() }
        assertEquals("schedule", alarmCalls.last().first)
        watch.end("t1")
        assertEquals("cancel", alarmCalls.last().first)
    }

    @Test
    fun `a due time that moves by under a minute does not ask for the wake-up again`() {
        val (here, _, _) = walking()
        repeat(5) {
            clock.now += 15_000L
            watch.onFix(gpsFix(here), FixProvider.GPS)
            runBlocking { watch.tick() }
        }
        assertEquals(1, alarmCalls.size, "one wake-up asked for: ${alarmCalls}")
    }

    @Test
    fun `a wake-up with nothing watched does nothing`() {
        runBlocking { watch.onAlarm() }
        assertTrue(delivered.isEmpty())
    }
}
