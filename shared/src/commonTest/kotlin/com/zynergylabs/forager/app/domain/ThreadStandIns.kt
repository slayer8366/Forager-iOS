package com.zynergylabs.forager.app.domain

import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.incrementAndFetch

// Common stand-ins for the JVM-only thread APIs the copied ReturnWatch tests use (kotlin.concurrent.thread, CyclicBarrier,
// CountDownLatch, AtomicReference, Collections.synchronizedList; dispatch 2026-12-04-return-watch-ios, RECORD -294;
// docs/audits/2026-12-04-return-watch-ios.md, section 5). Test code only. None of them takes a lock, so the only lock in
// play in those tests is ReturnWatch's own.

/**
 * Runs [body] on [count] new platform threads, one call each with its index, and returns once every thread has finished.
 * On the JVM `kotlin.concurrent.thread`; on iOS one `kotlin.native.concurrent.Worker` (a pthread) per call.
 */
expect fun onThreads(count: Int, body: (index: Int) -> Unit)

/**
 * As the Android tests' `CyclicBarrier` and threads: [count] threads, each released only once all have arrived, then
 * [body] with the thread's index. Returns everything any of them threw, in no order. The barrier spins on an atomic count.
 */
@OptIn(ExperimentalAtomicApi::class)
fun runTogether(count: Int, body: (index: Int) -> Unit): List<Throwable> {
    val arrived = AtomicInt(0)
    val failures = ConcurrentList<Throwable>()
    onThreads(count) { index ->
        try {
            arrived.incrementAndFetch()
            while (arrived.load() < count) {
                // Spin until every thread has arrived, so all start their work together.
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
