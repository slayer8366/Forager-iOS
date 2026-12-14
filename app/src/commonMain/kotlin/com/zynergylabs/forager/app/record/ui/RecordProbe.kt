package com.zynergylabs.forager.app.record.ui

import com.zynergylabs.forager.app.record.ARRIVAL_HOLD_MILLIS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** [RecordProbe.heldAtMs] before any "Arrived" has been held. */
const val NOT_HELD = -1L

/**
 * The record screen's probe (under the UI tests' argument only), shown under the card as `record.probe`: the way back's
 * reading ([WayBackProbe]) and `heldAtMs`, the system uptime in ms (the UIKit touch watcher's clock, UITouch.timestamp) at
 * which "Arrived" last began to be held, so a UI test can measure its Exit tap's down time against the hold's 10 s (app run
 * 49172315801). Main thread only.
 */
class RecordProbe {
    private var wayBack = WayBackProbe.NONE
    private var held = false
    var heldAtMs = NOT_HELD
        private set
    private val out = MutableStateFlow(recordProbeText(wayBack, heldAtMs))
    val text: StateFlow<String> get() = out

    fun wayBack(reading: WayBackProbe) {
        wayBack = reading
        publish()
    }

    /** The display's hold is now [nowHeld], seen at [nowMs] (system uptime, ms). */
    fun hold(nowHeld: Boolean, nowMs: Long) {
        heldAtMs = heldStampAfter(held, nowHeld, nowMs, heldAtMs)
        held = nowHeld
        publish()
    }

    private fun publish() {
        out.value = recordProbeText(wayBack, heldAtMs)
    }
}

/** The hold's stamp after a change from [wasHeld] to [nowHeld] at [nowMs]: a new stamp only when a hold begins. */
fun heldStampAfter(wasHeld: Boolean, nowHeld: Boolean, nowMs: Long, stamp: Long): Long = if (nowHeld && !wasHeld) nowMs else stamp

/**
 * The probe's text: the way back's fields, then `heldAtMs`, then `holdMs`, the hold's length the app runs with
 * ([ARRIVAL_HOLD_MILLIS]), so a test measures its tap against the app's own hold and not a copy of the number.
 */
fun recordProbeText(wayBack: WayBackProbe, heldAtMs: Long, holdMs: Long = ARRIVAL_HOLD_MILLIS): String =
    "${wayBack.text()};heldAtMs=$heldAtMs;holdMs=$holdMs"
