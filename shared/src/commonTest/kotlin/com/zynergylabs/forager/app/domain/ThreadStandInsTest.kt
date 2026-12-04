package com.zynergylabs.forager.app.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * The thread stand-ins' own checks (review S1, RECORD -297): a body that throws leaves no thread or Worker running, and a
 * barrier waiting for a thread that never arrives fails within its timeout instead of hanging. Not a copy of a Forager test;
 * not in shared/test-map.tsv.
 */
class ThreadStandInsTest {

    @Test
    fun `a body that throws is rethrown and leaves no thread running`() {
        val before = runningTestThreads()
        val thrown = assertFailsWith<IllegalStateException> {
            onThreads(4) { index -> if (index == 2) throw IllegalStateException("thread 2 threw") }
        }
        assertEquals("thread 2 threw", thrown.message)
        assertEquals(0, before, "no onThreads thread was running before")
        assertEquals(0, runningTestThreads(), "every thread or Worker onThreads started has ended")
    }

    @Test
    fun `a barrier waiting for a thread that never arrives fails within its timeout`() {
        val started = TimeSource.Monotonic.markNow()
        // Two threads wait for a third that is never started.
        val failures = runTogether(count = 2, waitFor = 3, timeout = 1.seconds) { error("the body must not run") }
        val took = started.elapsedNow()
        assertEquals(2, failures.size, "both waiting threads gave up: $failures")
        failures.forEach {
            assertTrue(it is AssertionError && it.message!!.startsWith("runTogether: the barrier gave up after 1s with 2 of 3"), "$it")
        }
        assertTrue(took < 10.seconds, "gave up in $took, within the timeout and the threads' start")
        assertEquals(0, runningTestThreads(), "and no thread is left running")
    }

    @Test
    fun `a barrier every thread reaches releases them all and runs every body`() {
        val ran = ConcurrentList<Int>()
        val failures = runTogether(8) { index -> ran += index }
        assertEquals(emptyList(), failures)
        assertEquals((0 until 8).toList(), ran.toList().sorted())
    }
}
