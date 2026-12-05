package com.zynergylabs.forager.app.sensor

import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.domain.pressureForPoint
import com.zynergylabs.forager.app.recording.IosBarometer
import com.zynergylabs.forager.app.recording.systemUptimeClock
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSProcessInfo

/**
 * The barometer's provider on the simulator (dispatch 2026-12-05-barometer-ios; report `docs/audits/2026-12-05-barometer-ios.md`,
 * sections 3 and 5): Android's units and no-barometer path, a denial taken as no barometer, timestamps on the holder's
 * uptime clock, through a fake [AltimeterSource]; and the real Core Motion altimeter, which the simulator lacks. Prints
 * BAROMETER lines (not gating).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IosPressureProviderTest {

    /** An altimeter whose availability and authorization are chosen, and whose readings and errors the test sends. */
    private class FakeAltimeter(
        override val available: Boolean = true,
        override val usageDescribed: Boolean = true,
        private val status: MotionAuthorization = MotionAuthorization.Authorized,
    ) : AltimeterSource {
        var authorizationReads = 0
        var starts = 0
        var stops = 0
        private var onReading: ((Double, Double) -> Unit)? = null
        private var onError: ((Long) -> Unit)? = null

        override val authorization: MotionAuthorization
            get() = status.also { authorizationReads++ }

        override fun start(onReading: (kPa: Double, timestampSeconds: Double) -> Unit, onError: (code: Long) -> Unit) {
            starts++
            this.onReading = onReading
            this.onError = onError
        }

        override fun stop() { stops++ }

        fun reading(kPa: Double, timestampSeconds: Double) = checkNotNull(onReading) { "not started" }(kPa, timestampSeconds)
        fun error(code: Long) = checkNotNull(onError) { "not started" }(code)
    }

    private val logged = mutableListOf<String>()

    /** The provider over [altimeter], its clock fixed at [nowNanos] for the printed clock check. */
    private fun provider(altimeter: AltimeterSource, nowNanos: Long = 0L) =
        IosPressureProvider(sourceFactory = { altimeter }, clock = { nowNanos }, log = { logged += it })

    @Test
    fun aReadingInKilopascalsBecomesHectopascalsStampedInNanosecondsOnTheUptimeClockAndReadingsFollowInOrder() = runTest {
        val altimeter = FakeAltimeter()
        val out = mutableListOf<PressureReading?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(altimeter).readings.toList(out) }
        assertEquals(1, altimeter.starts, "updates started on collection")
        altimeter.reading(kPa = 101.325, timestampSeconds = 1234.5)
        assertEquals(listOf<PressureReading?>(PressureReading(hPa = 1013.25f, elapsedRealtimeNanos = 1_234_500_000_000L)), out)
        altimeter.reading(kPa = 99.0, timestampSeconds = 1235.5)
        altimeter.reading(kPa = 98.5, timestampSeconds = 1236.25)
        println("BAROMETER fake readings: $out")
        assertEquals(
            listOf(1013.25f, 990.0f, 985.0f),
            out.map { it?.hPa },
            "hPa = kPa x 10, Android's unit",
        )
        assertEquals(listOf(1_234_500_000_000L, 1_235_500_000_000L, 1_236_250_000_000L), out.map { it?.elapsedRealtimeNanos })
        job.cancel()
    }

    @Test
    fun noAltimeterEmitsOneNullAndCompletesWithoutStartingOrReadingPermission() = runTest {
        val altimeter = FakeAltimeter(available = false)
        assertEquals(listOf<PressureReading?>(null), provider(altimeter).readings.toList(), "Android's no-barometer path")
        assertEquals(0, altimeter.starts)
        assertEquals(0, altimeter.authorizationReads, "a phone without the hardware never touches permission")
    }

    @Test
    fun noMotionUsageDescriptionInTheInfoPlistEmitsOneNullAndCompletesWithoutStartingOrReadingPermission() = runTest {
        val altimeter = FakeAltimeter(usageDescribed = false)
        assertEquals(listOf<PressureReading?>(null), provider(altimeter).readings.toList(), "never started without the key (Apple: a crash)")
        assertEquals(0, altimeter.starts)
        assertEquals(0, altimeter.authorizationReads)
        assertTrue(logged.any { "NSMotionUsageDescription" in it }, "the reason is logged: $logged")
    }

    @Test
    fun aDeniedPermissionEmitsOneNullAndCompletesWithoutStarting() = runTest {
        val altimeter = FakeAltimeter(status = MotionAuthorization.Denied)
        assertEquals(listOf<PressureReading?>(null), provider(altimeter).readings.toList())
        assertEquals(0, altimeter.starts)
    }

    @Test
    fun aRestrictedPermissionEmitsOneNullAndCompletesWithoutStarting() = runTest {
        val altimeter = FakeAltimeter(status = MotionAuthorization.Restricted)
        assertEquals(listOf<PressureReading?>(null), provider(altimeter).readings.toList())
        assertEquals(0, altimeter.starts)
    }

    @Test
    fun aPermissionNotYetAskedStartsUpdatesSoThePromptCanShow() = runTest {
        val altimeter = FakeAltimeter(status = MotionAuthorization.NotDetermined)
        val out = mutableListOf<PressureReading?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(altimeter).readings.toList(out) }
        assertEquals(1, altimeter.starts)
        altimeter.reading(kPa = 100.0, timestampSeconds = 10.0)
        assertEquals(listOf<PressureReading?>(PressureReading(1000.0f, 10_000_000_000L)), out)
        job.cancel()
    }

    @Test
    fun anErrorAfterAReadingStopsUpdatesThenEmitsOneNullAndCompletes() = runTest {
        val altimeter = FakeAltimeter()
        val out = mutableListOf<PressureReading?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(altimeter).readings.toList(out) }
        altimeter.reading(kPa = 100.0, timestampSeconds = 10.0)
        altimeter.error(code = 105L)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf(PressureReading(1000.0f, 10_000_000_000L), null), out, "the reading, then no barometer")
        assertTrue(job.isCompleted, "the flow completes after the null")
        assertTrue(altimeter.stops >= 1, "updates stopped on the error (Apple's advice)")
        assertTrue(logged.any { "105" in it }, "the error's code is logged, not swallowed: $logged")
    }

    @Test
    fun theCollectorGoneStopsUpdates() = runTest {
        val altimeter = FakeAltimeter()
        val readings = provider(altimeter).readings
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { readings.first() }
        assertEquals(1, altimeter.starts)
        altimeter.reading(kPa = 100.0, timestampSeconds = 10.0)
        testScheduler.advanceUntilIdle()
        assertTrue(job.isCompleted)
        assertEquals(1, altimeter.stops, "first() ends the collection, and updates stop")
    }

    @Test
    fun theFirstReadingsAgeOnTheHoldersClockIsLoggedAndAWarningWhenItWouldBeDroppedAsStale() = runTest {
        val fresh = FakeAltimeter()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(fresh, nowNanos = 10_500_000_000L).readings.toList() }
        fresh.reading(kPa = 100.0, timestampSeconds = 10.0)
        fresh.reading(kPa = 100.0, timestampSeconds = 11.0)
        job.cancel()
        assertEquals(1, logged.count { "age" in it }, "logged once, on the first reading: $logged")
        assertTrue(logged.single { "age" in it }.contains("500 ms"), "$logged")
        assertFalse(logged.any { "WARN" in it }, "half a second old is fresh: $logged")

        logged.clear()
        val stale = FakeAltimeter()
        val job2 = launch(UnconfinedTestDispatcher(testScheduler)) { provider(stale, nowNanos = 3_600_000_000_000L).readings.toList() }
        stale.reading(kPa = 100.0, timestampSeconds = 10.0)
        job2.cancel()
        println("BAROMETER clock check lines: $logged")
        assertTrue(logged.any { "WARN" in it }, "an hour off the holder's clock is warned of: $logged")
    }

    @Test
    fun aReadingStampedWithTheUptimeNowIsKeptByTheSharedFreshnessRuleOnTheHoldersClock() = runTest {
        val altimeter = FakeAltimeter()
        val out = mutableListOf<PressureReading?>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(altimeter).readings.toList(out) }
        val now = NSProcessInfo.processInfo.systemUptime
        altimeter.reading(kPa = 101.0, timestampSeconds = now)
        altimeter.reading(kPa = 101.0, timestampSeconds = now - 3.0)
        job.cancel()
        val clockNow = systemUptimeClock.nowNanos()
        println("BAROMETER pairing: reading at ${out[0]?.elapsedRealtimeNanos} ns, the holder's clock at $clockNow ns")
        assertEquals(1010.0f, pressureForPoint(out[0], clockNow + 500_000_000L), "the uptime now, half a second later: kept")
        assertNull(pressureForPoint(out[1], clockNow), "three seconds old: dropped as stale")
    }

    @Test
    fun theSimulatorHasNoAltimeterAndTheRealProviderTakesAndroidsNoBarometerPath() = runTest {
        val real = CoreMotionAltimeter()
        val available = real.available
        println("BAROMETER simulator: isRelativeAltitudeAvailable=$available, NSMotionUsageDescription in the test binary's Info.plist=${real.usageDescribed}")
        assertFalse(available, "predicted: the simulator has no barometer (if not, nothing is started here)")
        assertFalse(real.usageDescribed, "the test binary's Info.plist has no NSMotionUsageDescription: the real guard reads it as missing")
        assertEquals(listOf<PressureReading?>(null), IosPressureProvider().readings.toList())
    }

    @Test
    fun theRecordingHoldersDefaultBarometerIsThisProvider() {
        val wired: PressureProvider = IosBarometer
        assertTrue(wired is IosPressureProvider, "IosRecording's default pressure provider is Core Motion's, not the stand-in")
    }
}
