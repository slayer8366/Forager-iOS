package com.zynergylabs.forager.app.domain

import kotlin.native.concurrent.ObsoleteWorkersApi
import kotlin.native.concurrent.TransferMode
import kotlin.native.concurrent.Worker

// On Kotlin/Native: one Worker per index, each its own pthread, started, waited for, and terminated. The job is the
// non-capturing lambda Worker.execute requires; what it runs travels in [Job].
@OptIn(ObsoleteWorkersApi::class)
actual fun onThreads(count: Int, body: (index: Int) -> Unit) {
    val workers = List(count) { Worker.start(name = "onThreads-$it") }
    val futures = workers.mapIndexed { index, worker ->
        worker.execute(TransferMode.SAFE, { Job(body, index) }) { job -> job.body(job.index) }
    }
    futures.forEach { it.result }
    workers.forEach { it.requestTermination().result }
}

private class Job(val body: (index: Int) -> Unit, val index: Int)
