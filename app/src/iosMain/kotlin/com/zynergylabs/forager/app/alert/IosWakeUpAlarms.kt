package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.WakeUpAlarm
import com.zynergylabs.forager.app.domain.WakeUpAlarms
import kotlin.concurrent.Volatile

/**
 * The shared watches' wake-ups on iOS (step-2 dispatch; report `docs/audits/2026-12-05-step2-alerts-ios.md`, 1.3).
 *
 * - **Back by** (RECORD -321 Q2, "Schedule Back by ahead (Recommended)"): the wake-up *is* the alert. `BackByWatch` asks
 *   for it when a time is set or moved by "+30 min", and cancels it when the reminder ends (Clear, "I'm back", arrival
 *   after Return, the recording's end). So [schedule] hands iOS Back by's notification for that moment, under its one
 *   identifier (a new time replaces the pending one), and [cancel] removes the pending one. A schedule the centre accepted
 *   is remembered, so the live watch's own alert at that time is not posted a second time ([isScheduled]; the planner
 *   accepted this reading of Q2, RECORD -327).
 * - **Sundown**: nothing is scheduled (Q2: live while recording). A recording keeps Forager running, so the watch's 15 s
 *   loop and the fixes evaluate it; [schedule] says so once and answers `false`, which the watch takes as refused.
 */
class IosWakeUpAlarms(
    private val center: NotificationCenterPort,
    private val clock: CurrentTimeProvider,
    private val clockText: ClockText,
    /** The track Back by is set for now: the watch publishes it before it asks for the wake-up. */
    private val backByTrackId: () -> String?,
    private val log: (String) -> Unit = { println("IosWakeUpAlarms: $it") },
) : WakeUpAlarms {

    private data class Scheduled(val trackId: String, val atEpochMillis: Long)

    @Volatile private var accepted: Scheduled? = null
    @Volatile private var saidSundown = false

    override fun schedule(alarm: WakeUpAlarm, atEpochMillis: Long): Boolean = when (alarm) {
        WakeUpAlarm.BACK_BY -> {
            val trackId = backByTrackId()
            if (trackId == null) {
                log("WARN a Back by wake-up was asked for with no Back by set; nothing scheduled.")
                false
            } else {
                scheduleBackBy(trackId, atEpochMillis)
                true
            }
        }
        WakeUpAlarm.SUNDOWN -> {
            if (!saidSundown) {
                saidSundown = true
                log("The sundown alerts are not scheduled on iOS (RECORD -321 Q2: live while recording); the recording's loop and fixes evaluate them.")
            }
            false
        }
    }

    override fun cancel(alarm: WakeUpAlarm) {
        if (alarm != WakeUpAlarm.BACK_BY) return
        accepted = null
        center.removePending(listOf(BACK_BY_NOTIFICATION_IDENTIFIER))
    }

    /**
     * Hands iOS Back by's notification for [trackId] at [atEpochMillis]. Also the "+30 min" answer with no recording
     * running (RECORD -327, B: "Reschedule 30 min (Recommended)"), which has no watch to ask.
     */
    fun scheduleBackBy(trackId: String, atEpochMillis: Long) {
        val request = backByRequest(trackId, atEpochMillis, atEpochMillis - clock.nowEpochMillis() + 60_000L, clockText) // PLANT: never merged
        accepted = null
        center.add(request) { error ->
            if (error == null) {
                accepted = Scheduled(trackId, atEpochMillis)
            } else {
                log("WARN Back by could not be scheduled: ${error.domain} ${error.code} ${error.localizedDescription}; the running watch will post it at the time.")
            }
        }
    }

    /** Whether iOS accepted Back by's notification for exactly this track and time. */
    fun isScheduled(trackId: String, atEpochMillis: Long): Boolean = accepted == Scheduled(trackId, atEpochMillis)
}
