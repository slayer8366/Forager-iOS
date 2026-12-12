package com.zynergylabs.forager.app.frame


/**
 * The text of the UIKit touch watcher (option A, docs/audits/2026-12-11-lost-tap-ios.md): the last [keep] touches, each as
 * "#n x,y/active|inactive/inset|safe@down:phase@ms{detail}[recognisers]" (n counts every touch of the run), down the
 * touch's down time in milliseconds of system uptime (the clock of the activation events after `~`), the phase `ended`,
 * `cancelled` or `open`, the time from its down,
 * and the recognisers attached to the touch as UIKit reported them where it ended (class and state). No `;` (the probe's
 * separator).
 */
class UiKitTouchLog(private val keep: Int = 12) {
    private class Touch(val id: Long, val head: String, val downAt: Long, var tail: String = "open")

    /** Every touch's number in the run, kept or not, so a reader can tell which tap is which. */
    private var seq = 0

    private val touches = ArrayDeque<Touch>()

    fun began(id: Long, x: Double, y: Double, atMillis: Long, active: Boolean, inInset: Boolean) {
        seq++
        val head = "#$seq ${x.toInt()},${y.toInt()}/${if (active) "active" else "inactive"}/${if (inInset) "inset" else "safe"}@$atMillis"
        touches.addLast(Touch(id, head, atMillis))
        while (touches.size > keep) touches.removeFirst()
    }

    private val events = ArrayDeque<String>()

    /**
     * A touch ended or was cancelled. [detail], when given (at a cancel), is written between braces as the Swift side gives it
     * (`iosApp/ForagerApp/TouchWatch.swift`: the app's state, the touch's view at its down and now, the moves between the down
     * and the cancel, the cancel event's time and its delivery lag).
     */
    fun ended(id: Long, cancelled: Boolean, atMillis: Long, recognizers: List<String>, detail: String = "") {
        val t = touches.lastOrNull { it.id == id } ?: return
        val braces = if (detail.isEmpty()) "" else "{$detail}"
        t.tail = "${if (cancelled) "cancelled" else "ended"}@${atMillis - t.downAt}ms$braces[${recognizers.joinToString(",")}]"
    }

    /** An activation change (the app's or the scene's) at [atMillis] of system uptime, the clock of each touch's down time. */
    fun event(name: String, atMillis: Long) {
        events.addLast("$name@$atMillis")
        while (events.size > keep) events.removeFirst()
    }

    fun text(): String {
        val t = touches.joinToString("|") { "${it.head}:${it.tail}" }
        return if (events.isEmpty()) t else "$t~${events.joinToString(",")}"
    }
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

    /** From the Swift recogniser: a touch came down at ([x], [y]) in window points. */
    fun began(id: Long, x: Double, y: Double, atMillis: Long, active: Boolean, inInset: Boolean) {
        log.began(id, x, y, atMillis, active, inInset)
        publishLater()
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
            onChange(log.text())
        }
    }

    fun text(): String = log.text()

    internal fun resetForTests() {
        requested = false
        onChange = {}
        log = UiKitTouchLog()
    }
}
