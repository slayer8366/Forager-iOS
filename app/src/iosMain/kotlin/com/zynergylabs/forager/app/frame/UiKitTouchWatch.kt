package com.zynergylabs.forager.app.frame

import kotlin.math.roundToLong

/**
 * The text of the UIKit touch watcher (option A, docs/audits/2026-12-11-lost-tap-ios.md): the last [keep] touches, each as
 * "#n x,y/active|inactive/inset|safe@down:phase@ms{detail}[recognisers]" (n counts every touch of the run), down the
 * touch's down time in milliseconds of system uptime (the clock of the activation events after `~`), the phase `ended`,
 * `cancelled` or `open`, the time from its down,
 * and the recognisers attached to the touch as UIKit reported them where it ended (class and state). After that, where the
 * Swift side gave them (T3, docs/audits/2026-12-11-lost-tap-ios.md, section 11), a group "(type=<t>,r=<radius>,gate=<state>@<ms>
 * >...)": the touch's type and major radius at its down, and the system gesture gate's state each time it changed, with its
 * time from the down. [probeText] adds the run's counts after `^`. No `;` (the probe's separator).
 */
class UiKitTouchLog(private val keep: Int = 12) {
    private class Touch(val id: Long, val head: String, val downAt: Long, val kind: String, var tail: String = "open") {
        val open get() = tail == "open"
        /** The gate's states, each where it changed, as "state@ms from the down". */
        val gates = mutableListOf<Pair<String, Long>>()
    }

    /** Every touch's number in the run, kept or not, so a reader can tell which tap is which; also the counts' taps. */
    private var seq = 0
    private var endedCount = 0
    private var cancelledCount = 0

    private val touches = ArrayDeque<Touch>()

    /** [touchType] and [majorRadius] as UIKit gave them at the down (T3); empty and negative when not given. */
    fun began(
        id: Long, x: Double, y: Double, atMillis: Long, active: Boolean, inInset: Boolean,
        touchType: String = "", majorRadius: Double = -1.0,
    ) {
        seq++
        val head = "#$seq ${x.toInt()},${y.toInt()}/${if (active) "active" else "inactive"}/${if (inInset) "inset" else "safe"}@$atMillis"
        val kind = listOfNotNull(
            touchType.ifEmpty { null }?.let { "type=$it" },
            if (majorRadius >= 0) "r=${(majorRadius * 10).roundToLong() / 10.0}" else null,
        ).joinToString(",")
        touches.addLast(Touch(id, head, atMillis, kind))
        while (touches.size > keep) touches.removeFirst()
    }

    /**
     * The system gesture gate's [state] for an open touch at [atMillis] (system uptime), written only where it changed. The
     * Swift side reads it at the touch's own events and while the touch is held (TouchWatch.swift); after the end it is dropped.
     */
    fun gate(id: Long, state: String, atMillis: Long): Boolean {
        val t = touches.lastOrNull { it.id == id } ?: return false
        if (!t.open || t.gates.lastOrNull()?.first == state) return false
        t.gates.add(state to atMillis - t.downAt)
        return true
    }

    private val events = ArrayDeque<String>()

    /**
     * A touch ended or was cancelled. [detail], when given (at a cancel), is written between braces as the Swift side gives it
     * (`iosApp/ForagerApp/TouchWatch.swift`: the app's state, the touch's view at its down and now, the moves between the down
     * and the cancel, the cancel event's time and its delivery lag).
     */
    fun ended(id: Long, cancelled: Boolean, atMillis: Long, recognizers: List<String>, detail: String = "") {
        val t = touches.lastOrNull { it.id == id } ?: return
        if (!t.open) return
        if (cancelled) cancelledCount++ else endedCount++
        val braces = if (detail.isEmpty()) "" else "{$detail}"
        t.tail = "${if (cancelled) "cancelled" else "ended"}@${atMillis - t.downAt}ms$braces[${recognizers.joinToString(",")}]"
    }

    /** An activation change (the app's or the scene's) at [atMillis] of system uptime, the clock of each touch's down time. */
    fun event(name: String, atMillis: Long) {
        events.addLast("$name@$atMillis")
        while (events.size > keep) events.removeFirst()
    }

    fun text(): String {
        val t = touches.joinToString("|") { "${it.head}:${it.tail}${group(it)}" }
        return if (events.isEmpty()) t else "$t~${events.joinToString(",")}"
    }

    private fun group(t: Touch): String {
        val gate = if (t.gates.isEmpty()) null else "gate=" + t.gates.joinToString(">") { (s, ms) -> "$s@$ms" }
        val inside = listOfNotNull(t.kind.ifEmpty { null }, gate).joinToString(",")
        return if (inside.isEmpty()) "" else "($inside)"
    }

    /** The run's counts (T3's per-test summary): every touch's down, and how many ended and were cancelled; open ones neither. */
    fun counts(): String = "taps=$seq,ended=$endedCount,cancelled=$cancelledCount"

    /** What the probe shows: [text], then the counts after `^`. */
    fun probeText(): String = "${text()}^${counts()}"
}

/**
 * Option A's watcher, test mode only. Kotlin/Native does not expose UIKit's recogniser-subclass methods, so the recogniser
 * itself is Swift (`iosApp/ForagerApp/TouchWatch.swift`, compiled only in a Debug build), and it installs itself only when
 * [requested] is true, which only `frameTestMode` sets (the probe, in a debug build). It reports each touch here.
 *
 * It cannot change delivery: `cancelsTouchesInView`, `delaysTouchesBegan` and `delaysTouchesEnded` are false; it goes from
 * "possible" to "failed" when a sequence's last touch is gone (so UIKit resets it): it never begins, never recognises; it
 * neither prevents another recogniser nor can be prevented. Compose's recogniser cancels its touches for another only when that one is ongoing, "began" or "changed"
 * (`InputViews.ios.kt:294` to `:298` in Compose 1.12.2), which this one never is, so it cannot itself be cancel path (d).
 */
object UiKitTouchWatch {
    var requested = false
        private set
    private var log = UiKitTouchLog()
    private var onChange: (String) -> Unit = {}

    /** Asks for the watcher (test mode only); its text goes to [write] on every touch event. */
    fun request(write: (String) -> Unit) {
        requested = true
        onChange = write
    }

    private var publishPending = false

    /** From the Swift recogniser: a touch came down at ([x], [y]) in window points; its type and major radius (T3). */
    fun began(id: Long, x: Double, y: Double, atMillis: Long, active: Boolean, inInset: Boolean, touchType: String, majorRadius: Double) {
        log.began(id, x, y, atMillis, active, inInset, touchType, majorRadius)
        publishLater()
    }

    /** From the Swift recogniser: the system gesture gate's state for a held touch (T3); written only where it changed. */
    fun gate(id: Long, state: String, atMillis: Long) {
        if (log.gate(id, state, atMillis)) publishLater()
    }

    /** From the Swift recogniser: a touch ended or was cancelled; [recognizers] as "Class=state"; [detail] at a cancel. */
    fun ended(id: Long, cancelled: Boolean, atMillis: Long, recognizers: List<String>, detail: String) {
        log.ended(id, cancelled, atMillis, recognizers, detail)
        publishLater()
    }

    /** From the Swift side: an activation change of the app or the scene, in milliseconds of system uptime. */
    fun event(name: String, atMillis: Long) {
        log.event(name, atMillis)
        publishLater()
    }

    /**
     * The review's S3: inside UIKit's touch dispatch only the plain log is written; the probe's Compose state is written on
     * the main loop's next turn, so the watcher does not change Compose state while the touches under study are delivered.
     */
    private fun publishLater() {
        if (publishPending) return
        publishPending = true
        platform.darwin.dispatch_async(platform.darwin.dispatch_get_main_queue()) {
            publishPending = false
            onChange(log.probeText())
        }
    }

    fun text(): String = log.text()

    internal fun resetForTests() {
        requested = false
        onChange = {}
        log = UiKitTouchLog()
    }
}
