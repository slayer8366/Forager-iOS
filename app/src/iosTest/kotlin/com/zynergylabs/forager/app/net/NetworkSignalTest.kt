package com.zynergylabs.forager.app.net

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The "no signal" rule, ported with Android's `NetworkSignalTest` (Forager pre-main, `app/src/test/.../domain/`): switch
 * to Trail Map after 5 s without a validated network, back after 30 s with one, and a change that does not last its delay
 * is dropped. Driven in virtual time through [noSignalWithHysteresis], the function the app's [NetworkSignal] goes
 * through. On iOS "validated" is `nw_path_monitor`'s satisfied (the owner, 2026-12-20: "Accept it (Recommended)").
 *
 * Every timing is Android's number written out (5 s, 30 s), never the code's constant, so a wrong constant turns them red.
 * Every test cancels its collector inside the body, so no pending delay outlives it.
 */
class NetworkSignalTest {

    private fun TestScope.startCollecting(input: MutableSharedFlow<Boolean>, out: MutableList<Boolean>) =
        launch { noSignalWithHysteresis(input).collect { out += it } }

    @Test
    fun theDelaysAreThePlanners5sAnd30s() {
        assertEquals(5_000L, NO_SIGNAL_SWITCH_DELAY_MS)
        assertEquals(30_000L, SIGNAL_RETURN_SWITCH_DELAY_MS)
    }

    @Test
    fun theFirstReadingIsTakenAtOnceWithNoDelayEitherWay() = runTest {
        for (validated in listOf(true, false)) {
            val input = MutableSharedFlow<Boolean>(replay = 1)
            val out = mutableListOf<Boolean>()
            val job = startCollecting(input, out)
            input.emit(validated)
            runCurrent()
            assertEquals(listOf(!validated), out, "validated=$validated")
            job.cancel()
        }
    }

    @Test
    fun losingTheSignalSwitchesToNoSignalOnlyAfter5s() = runTest {
        val input = MutableSharedFlow<Boolean>(replay = 1)
        val out = mutableListOf<Boolean>()
        val job = startCollecting(input, out)
        input.emit(true)
        runCurrent()
        input.emit(false)
        advanceTimeBy(4_999)
        runCurrent()
        assertEquals(listOf(false), out, "still the chosen map at 4.999 s")
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(false, true), out, "no signal at 5 s")
        job.cancel()
    }

    @Test
    fun theSignalBackSwitchesOnlyAfter30s() = runTest {
        val input = MutableSharedFlow<Boolean>(replay = 1)
        val out = mutableListOf<Boolean>()
        val job = startCollecting(input, out)
        input.emit(false)
        runCurrent()
        input.emit(true)
        advanceTimeBy(29_999)
        runCurrent()
        assertEquals(listOf(true), out, "still Trail Map at 29.999 s")
        advanceTimeBy(1)
        runCurrent()
        assertEquals(listOf(true, false), out, "the chosen map at 30 s")
        job.cancel()
    }

    @Test
    fun aSignalThatFlickersBackAndForthNeverSwapsTheMap() = runTest {
        val input = MutableSharedFlow<Boolean>(replay = 1)
        val out = mutableListOf<Boolean>()
        val job = startCollecting(input, out)
        input.emit(true)
        runCurrent()
        // Lost for 4 s at a time, back for 1 s: never 5 s without.
        repeat(10) {
            input.emit(false)
            advanceTimeBy(4_000)
            runCurrent()
            input.emit(true)
            advanceTimeBy(1_000)
            runCurrent()
        }
        assertEquals(listOf(false), out)

        // Once switched, back for 20 s at a time: never 30 s with.
        input.emit(false)
        advanceTimeBy(5_000)
        runCurrent()
        repeat(5) {
            input.emit(true)
            advanceTimeBy(20_000)
            runCurrent()
            input.emit(false)
            advanceTimeBy(1_000)
            runCurrent()
        }
        assertEquals(listOf(false, true), out)
        job.cancel()
    }

    /** The debug seam's fake (`fake-signal`): its state is what it was given, then each change. */
    @Test
    fun theFakeSignalGivesItsStateThenEachChange() = runTest {
        val fake = FakeNetworkSignal(validated = false)
        val out = mutableListOf<Boolean>()
        val job = launch { fake.validated.collect { out += it } }
        runCurrent()
        fake.set(true)
        runCurrent()
        fake.set(true)
        runCurrent()
        fake.set(false)
        runCurrent()
        assertEquals(listOf(false, true, false), out)
        job.cancel()
    }
}
