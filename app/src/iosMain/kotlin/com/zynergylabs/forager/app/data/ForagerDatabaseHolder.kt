package com.zynergylabs.forager.app.data

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.domain.AbandonedTracksSweep
import com.zynergylabs.forager.app.domain.EndAbandonedTracksUseCase
import com.zynergylabs.forager.app.domain.ErrorLog
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The process's one database and its one abandoned-track sweep (RECORD -348, the planner's Q-J6): every piece that reads
 * or writes tracks asks here, so one Room instance is open on the file, and the Journal never lists a track left open by
 * a killed process as "recording" before the sweep (W5, -313) has ended it.
 *
 * - [repositories] opens the database at the first call ([ForagerRepositories.open]) and hands the same one to every later
 *   call. A failed open is thrown to that caller and tried again at the next.
 * - [sweptOnce] runs this process's sweep (shared `EndAbandonedTracksUseCase`: tracks started before
 *   [processStartedAtEpochMillis] and still open are ended at their last stored point, never the one the return watch is
 *   for) the first time it is called and gives every caller that same result, while it runs and after. A failed sweep is
 *   not kept: the next call runs it again. J's record screen moves onto this for its W5 message (the planner, RECORD -348).
 *
 * Main-thread callers may call both from any coroutine; each is serialised by its own lock.
 */
class ForagerDatabaseHolder internal constructor(
    private val open: suspend () -> ForagerRepositories,
    private val processStartedAtEpochMillis: Long,
    private val watchedTrackId: () -> String?,
) {
    private val openLock = Mutex()
    private val sweepLock = Mutex()
    private var opened: ForagerRepositories? = null
    private var swept: AbandonedTracksSweep? = null

    suspend fun repositories(): ForagerRepositories = openLock.withLock { opened ?: open().also { opened = it } }

    suspend fun sweptOnce(): Result<AbandonedTracksSweep> = sweepLock.withLock {
        swept?.let { return@withLock Result.success(it) }
        val result = try {
            val tracks = repositories().tracks
            EndAbandonedTracksUseCase(
                trackRepository = tracks,
                watchedTrackId = watchedTrackId,
                errorLog = ErrorLog { tag, message, error -> println("$tag: $message ($error)") },
            )(processStartedAtEpochMillis)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            Result.failure(e)
        }
        result.onSuccess { sweep ->
            swept = sweep
            println("DATABASE: swept, ended ${sweep.ended.size}, ended with no stored point ${sweep.endedWithNoStoredPoint.size}")
        }.onFailure { println("DATABASE: the abandoned-track sweep failed: $it") }
    }

    companion object {
        private var shared: ForagerDatabaseHolder? = null

        /**
         * The process's holder, made at the first call with that call's [processStartedAtEpochMillis] (the launch time
         * `MainViewController()` captures, RECORD -319) and [databasePath]; later calls' arguments are not read. The return
         * watch is K's one (`IosAlerts.shared.returnWatch`). Main thread only.
         */
        fun of(
            processStartedAtEpochMillis: Long,
            databasePath: String = ForagerRepositories.defaultDatabasePath(),
        ): ForagerDatabaseHolder = shared ?: ForagerDatabaseHolder(
            open = { ForagerRepositories.open(databasePath) },
            processStartedAtEpochMillis = processStartedAtEpochMillis,
            watchedTrackId = { IosAlerts.shared.returnWatch.state.value.trackId },
        ).also { shared = it }
    }
}
