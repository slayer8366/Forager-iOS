package com.zynergylabs.forager.app.sensor

import com.zynergylabs.forager.app.domain.PressureReading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import platform.Foundation.NSNumber

/**
 * The review's S2 and S3 (RECORD -316; report `docs/audits/2026-12-05-barometer-ios.md`, section 9) on the simulator: the
 * Info.plist guard that stands between a missing `NSMotionUsageDescription` and a crash, read through the same function the
 * real altimeter uses; and the hold, which a throwing start must not leave behind.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IosPressureProviderGuardTest {

    /** The owner's words for the Motion & Fitness prompt (RECORD -315), as `iosApp/project.yml` carries them. */
    private val approved = "Forager uses your iPhone's barometer while recording to measure the heights of your walk more precisely."

    /** An altimeter with an altimeter and an undecided permission, whose guard is the real function over [info]. */
    private class Source(private val info: Map<String, Any>, private val startThrows: Boolean = false) : AltimeterSource {
        var starts = 0
        override val available = true
        override val usageDescribed: Boolean get() = motionUsageDescribed { info[it] }
        override val authorization = MotionAuthorization.NotDetermined
        override fun start(onReading: (kPa: Double, timestampSeconds: Double) -> Unit, onError: (code: Long) -> Unit) {
            starts++
            if (startThrows) throw StartRefused()
        }
        override fun stop() = Unit
    }

    /** Its own type, so it cannot be confused with callbackFlow's own IllegalStateException. */
    private class StartRefused : Exception("start refused")

    private fun provider(source: AltimeterSource) = IosPressureProvider(sourceFactory = { source }, clock = { 0L }, log = {})

    @Test
    fun theGuardAsksForApplesKeyAndCountsOnlyAStringThatIsNotBlank() {
        val asked = mutableListOf<String>()
        assertTrue(motionUsageDescribed { asked += it; approved }, "the approved line counts")
        assertEquals(listOf("NSMotionUsageDescription"), asked, "the key is spelled as Apple's, asked once")
        assertFalse(motionUsageDescribed { null }, "a missing key: not described")
        assertFalse(motionUsageDescribed { "" }, "an empty string: treated as missing (its effect on Core Motion is unknown)")
        assertFalse(motionUsageDescribed { "   " }, "spaces only: treated as missing")
        assertFalse(motionUsageDescribed { NSNumber(int = 1) }, "not a string: treated as missing")
    }

    @Test
    fun withTheApprovedLineTheProviderStartsAndWithTheKeyMissingItEmitsOneNullAndStartsNothing() = runTest {
        val described = Source(mapOf("NSMotionUsageDescription" to approved))
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(described).readings.toList() }
        assertEquals(1, described.starts, "the key present: updates start")
        job.cancel()

        val missing = Source(emptyMap())
        assertEquals(listOf<PressureReading?>(null), provider(missing).readings.toList(), "the key missing: no barometer")
        assertEquals(0, missing.starts, "the key missing: nothing started, so no crash")

        val empty = Source(mapOf("NSMotionUsageDescription" to ""))
        assertEquals(listOf<PressureReading?>(null), provider(empty).readings.toList(), "an empty line: no barometer")
        assertEquals(0, empty.starts)
    }

    @Test
    fun aStartThatThrowsLeavesNothingHeldAndAnOrdinaryCollectionHoldsOneOnlyWhileItRuns() = runTest {
        val before = IosPressureProvider.heldCount()
        val failing = Source(mapOf("NSMotionUsageDescription" to approved), startThrows = true)
        assertFailsWith<StartRefused> { provider(failing).readings.toList() }
        assertEquals(1, failing.starts)
        assertEquals(before, IosPressureProvider.heldCount(), "a start that threw is not held")

        val ordinary = Source(mapOf("NSMotionUsageDescription" to approved))
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { provider(ordinary).readings.toList() }
        assertEquals(before + 1, IosPressureProvider.heldCount(), "held while it runs")
        job.cancel()
        testScheduler.advanceUntilIdle()
        assertEquals(before, IosPressureProvider.heldCount(), "released when the collector goes")
    }
}
