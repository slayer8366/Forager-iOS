package com.zynergylabs.forager.app.domain

import com.zynergylabs.forager.app.domain.RecordingSessionRig.Companion.keptFix
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * [RecordingSession]'s flush rule in virtual time (the owner, "Virtual-time tests (Recommended)", RECORD -2287): the
 * kept points are written when the buffer holds [RecordingSession.FLUSH_BATCH_SIZE], or every
 * [RecordingSession.FLUSH_INTERVAL_MILLIS] from the start, whichever comes first. Until the session was shared nothing
 * tested the 30 s timer at all (the design report, section 3): the service's tests run in real time, with every point
 * written by the batch of twenty or the Stop.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecordingSessionFlushTest {

    @Test
    fun `nineteen kept points wait for the 30 s timer and are written then once`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        (1..19).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals(0, rig.writes.size, "nothing is written before the timer")
        advanceTimeBy(29_999L); settle()
        assertEquals(0, rig.writes.size, "nor 1 ms before it")
        advanceTimeBy(1L); settle()
        assertEquals(listOf((1..19).map { keptFix(it).timestampEpochMillis }), rig.writes.map { b -> b.map { it.timestampEpochMillis } }, "the timer writes the nineteen, in order")
        advanceTimeBy(30_000L); settle()
        assertEquals(1, rig.writes.size, "an empty buffer writes nothing")
    }

    @Test
    fun `the twentieth kept point writes at once and the timer is not reset by it`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        advanceTimeBy(10_000L); settle()
        (1..20).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals(listOf(20), rig.writes.map { it.size }, "the batch of twenty is written at the twentieth point, at 10 s")
        (21..25).forEach { rig.send(keptFix(it)) }
        settle()
        advanceTimeBy(19_999L); settle()
        assertEquals(listOf(20), rig.writes.map { it.size }, "the five wait")
        advanceTimeBy(1L); settle()
        assertEquals(listOf(20, 5), rig.writes.map { it.size }, "the timer writes them at 30 s from the start, not 30 s from the batch")
    }

    @Test
    fun `a stop's flush after the jobs are cancelled writes what is left and nothing twice`() = runTest {
        val rig = RecordingSessionRig().also { it.launch(backgroundScope) }
        settle()
        (1..7).forEach { rig.send(keptFix(it)) }
        settle()
        backgroundScope.coroutineContext[kotlinx.coroutines.Job]!!.cancelChildren()
        settle()
        rig.session.flush()
        assertEquals(listOf(7), rig.writes.map { it.size }, "the seven, once")
        rig.session.flush()
        advanceTimeBy(60_000L); settle()
        assertEquals(listOf(7), rig.writes.map { it.size }, "a second flush and the cancelled timer write nothing")
    }

    @Test
    fun `a failed write is logged with its count and its points are not written again`() = runTest {
        val rig = RecordingSessionRig(failWrites = true).also { it.launch(backgroundScope) }
        settle()
        (1..3).forEach { rig.send(keptFix(it)) }
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals(listOf("Couldn't persist 3 point(s) for track '${RecordingSessionRig.TRACK_ID}'."), rig.warnings)
        rig.failWrites = false
        rig.send(keptFix(4))
        settle()
        advanceTimeBy(30_000L); settle()
        assertEquals(listOf(listOf(keptFix(4).timestampEpochMillis)), rig.writes.map { b -> b.map { it.timestampEpochMillis } }, "only the point kept after the failure")
        assertTrue(rig.infos.isEmpty())
    }

    @Test
    fun `a stop during a batch write in flight cancels that write and the stop's flush does not write the batch again`() = runTest {
        // Today's behaviour, pinned and not changed (the design report, section 4, "A cancelled write"): the batch is
        // swapped out of the buffer before its write, so a stop that cancels the write loses it, and the stop's own
        // flush finds the buffer empty. With a write that cannot be cancelled once begun, the batch would be stored
        // once instead; this fake's write is cancellable.
        val gate = CompletableDeferred<Unit>()
        val rig = RecordingSessionRig(writeGate = gate)
        val recording = Job(backgroundScope.coroutineContext[Job])
        rig.launch(CoroutineScope(backgroundScope.coroutineContext + recording))
        settle()
        (1..20).forEach { rig.send(keptFix(it)) }
        settle()
        assertEquals(listOf(20), rig.writesBegun.map { it.size }, "the batch of twenty has begun its write, and waits")
        assertEquals(0, rig.writes.size)
        // The holder's stop: cancel the recording's job, then flush from outside it. The gate opens between the two,
        // so a write the stop's flush began would not wait.
        recording.cancel()
        settle()
        gate.complete(Unit)
        rig.session.flush()
        advanceTimeBy(60_000L); settle()
        assertEquals(listOf(20), rig.writesBegun.map { it.size }, "no second write begun: the stop's flush found the buffer empty")
        assertEquals(0, rig.writes.size, "the cancelled batch is not stored")
        assertEquals(emptyList<String>(), rig.warnings, "nor logged as a failed write")
    }
}
