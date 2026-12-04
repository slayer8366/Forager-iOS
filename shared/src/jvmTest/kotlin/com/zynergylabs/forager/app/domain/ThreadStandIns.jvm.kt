package com.zynergylabs.forager.app.domain

import kotlin.concurrent.thread

// On the JVM, as the Android tests: kotlin.concurrent.thread, one per index, then join.
actual fun onThreads(count: Int, body: (index: Int) -> Unit) {
    (0 until count).map { index -> thread { body(index) } }.forEach { it.join() }
}
