package com.zynergylabs.forager.app.domain

import kotlin.concurrent.thread

// On the JVM, as the Android tests: kotlin.concurrent.thread, one per index, joined in a finally (review S1, RECORD -297);
// what a body throws is caught on its thread and the first is rethrown after every thread has ended, as on iOS.
actual fun onThreads(count: Int, body: (index: Int) -> Unit) {
    val threads = mutableListOf<Thread>()
    val thrown = ConcurrentList<Throwable>()
    try {
        repeat(count) { index ->
            threads += thread(name = "$THREAD_NAME_PREFIX$index") {
                try {
                    body(index)
                } catch (t: Throwable) {
                    thrown += t
                }
            }
        }
    } finally {
        threads.forEach { it.join() }
    }
    thrown.toList().firstOrNull()?.let { throw it }
}

actual fun runningTestThreads(): Int = Thread.getAllStackTraces().keys.count { it.isAlive && it.name.startsWith(THREAD_NAME_PREFIX) }
