package com.zynergylabs.forager.app.domain

import kotlin.native.concurrent.ObsoleteWorkersApi
import kotlin.native.concurrent.TransferMode
import kotlin.native.concurrent.Worker

// On Kotlin/Native: one Worker per index, each its own pthread, started, waited for, and terminated. The job is the
// non-capturing lambda Worker.execute requires; what it runs travels in [Job]. Each job catches what its body throws and
// returns it, so a Worker never ends a job by throwing; the first one is rethrown here only after every Worker started has
// been terminated, in a finally (review S1, RECORD -297), whatever happened before.
@OptIn(ObsoleteWorkersApi::class)
actual fun onThreads(count: Int, body: (index: Int) -> Unit) {
    val workers = mutableListOf<Worker>()
    val thrown = mutableListOf<Throwable>()
    try {
        repeat(count) { workers += Worker.start(name = "$THREAD_NAME_PREFIX$it") }
        val futures = workers.mapIndexed { index, worker ->
            worker.execute(TransferMode.SAFE, { Job(body, index) }) { job ->
                try {
                    job.body(job.index)
                    null
                } catch (t: Throwable) {
                    t
                }
            }
        }
        futures.forEach { future -> future.result?.let { thrown += it } }
    } finally {
        workers.forEach { it.requestTermination().result }
    }
    thrown.firstOrNull()?.let { throw it }
}

@OptIn(ObsoleteWorkersApi::class, ExperimentalStdlibApi::class)
actual fun runningTestThreads(): Int = Worker.activeWorkers.count { it.name?.startsWith(THREAD_NAME_PREFIX) == true }

private class Job(val body: (index: Int) -> Unit, val index: Int)
