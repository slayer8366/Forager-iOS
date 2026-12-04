package com.zynergylabs.forager.app.domain

import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

// Common stand-ins for the JVM-only thread APIs the copied ReturnWatch tests use (kotlin.concurrent.thread, CyclicBarrier,
// CountDownLatch, AtomicReference, Collections.synchronizedList; dispatch 2026-12-04-return-watch-ios, RECORD -294;
// docs/audits/2026-12-04-return-watch-ios.md, section 5). Test code only. None of them takes a lock, so the only lock in
// play in those tests is ReturnWatch's own.

/**
 * Runs [body] on [count] new platform threads, one call each with its index, and returns once every thread has finished.
 * On the JVM `kotlin.concurrent.thread`; on iOS one `kotlin.native.concurrent.Worker` (a pthread) per call. The threads are
 * always ended (joined, or the Workers terminated) before it returns or throws; the first thing a body threw is rethrown
 * after that (review S1, RECORD -297).
 */
expect fun onThreads(count: Int, body: (index: Int) -> Unit)

/** How many threads [onThreads] started are still running (named with [THREAD_NAME_PREFIX]). For ThreadStandInsTest. */
expect fun runningTestThreads(): Int

/** The name every thread [onThreads] starts begins with. */
const val THREAD_NAME_PREFIX = "onThreads-"

/**
 * How long [runTogether]'s barrier waits for every thread to arrive before it gives up with a failure, so a thread that never
 * starts fails the test instead of hanging the job (review S1, RECORD -297). Far above the time threads take to start.
 */
val BARRIER_TIMEOUT: Duration = 30.seconds

/**
 * As the Android tests' `CyclicBarrier` and threads: [count] threads, each released only once all have arrived, then
 * [body] with the thread's index. Returns everything any of them threw, in no order. The barrier spins on an atomic count.
 */
fun runTogether(count: Int, body: (index: Int) -> Unit): List<Throwable> = runTogether(count, count, BARRIER_TIMEOUT, body)

/**
 * [runTogether] with the barrier's parts given: [count] threads, released once [waitFor] have arrived, each giving up after
 * [timeout] with an [AssertionError] in the list returned. Only ThreadStandInsTest passes a [waitFor] other than [count].
 * The release is still the count alone; the clock is read while spinning only to give up.
 */
@OptIn(ExperimentalAtomicApi::class)
fun runTogether(count: Int, waitFor: Int, timeout: Duration, body: (index: Int) -> Unit): List<Throwable> {
    val arrived = AtomicInt(0)
    val failures = ConcurrentList<Throwable>()
    onThreads(count) { index ->
        try {
            val deadline = TimeSource.Monotonic.markNow() + timeout
            arrived.incrementAndFetch()
            while (arrived.load() < waitFor) {
                // Spin until every thread has arrived, so all start their work together; give up at the deadline.
                if (deadline.hasPassedNow()) {
                    throw AssertionError(
                        "runTogether: the barrier gave up after $timeout with ${arrived.load()} of $waitFor threads arrived",
                    )
                }
            }
            body(index)
        } catch (t: Throwable) {
            failures += t
        }
    }
    return failures.toList()
}

/**
 * A list several threads can add to at once, in place of `Collections.synchronizedList`: copy on write, swapped in by
 * compare-and-set, with no lock.
 */
@OptIn(ExperimentalAtomicApi::class)
class ConcurrentList<T> {
    private val items = AtomicReference<List<T>>(emptyList())

    operator fun plusAssign(item: T) {
        while (true) {
            val old = items.load()
            if (items.compareAndSet(old, old + item)) return
        }
    }

    val size: Int get() = items.load().size

    fun single(): T = items.load().single()

    fun clear() = items.store(emptyList())

    fun toList(): List<T> = items.load()
}
