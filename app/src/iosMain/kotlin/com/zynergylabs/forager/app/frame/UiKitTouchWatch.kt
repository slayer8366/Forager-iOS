package com.zynergylabs.forager.app.frame


/**
 * The text of the UIKit touch watcher (option A, docs/audits/2026-12-11-lost-tap-ios.md): the last [keep] touches, each as
 * "x,y/active|inactive/inset|safe:phase@ms[recognisers]", the phase `ended`, `cancelled` or `open`, the time from its down,
 * and the recognisers attached to the touch as UIKit reported them where it ended (class and state). No `;` (the probe's
 * separator).
 */
class UiKitTouchLog(private val keep: Int = 3) {
    private class Touch(val id: Long, val head: String, val downAt: Long, var tail: String = "open")

    private val touches = ArrayDeque<Touch>()

    fun began(id: Long, x: Double, y: Double, atMillis: Long, active: Boolean, inInset: Boolean) {
        val head = "${x.toInt()},${y.toInt()}/${if (active) "active" else "inactive"}/${if (inInset) "inset" else "safe"}"
        touches.addLast(Touch(id, head, atMillis))
        while (touches.size > keep) touches.removeFirst()
    }

    fun ended(id: Long, cancelled: Boolean, atMillis: Long, recognizers: List<String>) {
        val t = touches.lastOrNull { it.id == id } ?: return
        t.tail = "${if (cancelled) "cancelled" else "ended"}@${atMillis - t.downAt}ms[${recognizers.joinToString(",")}]"
    }

    fun text(): String = touches.joinToString("|") { "${it.head}:${it.tail}" }
}

/**
 * Option A's watcher, test mode only. Kotlin/Native does not expose UIKit's recogniser-subclass methods, so the recogniser
 * itself is Swift (`iosApp/ForagerApp/TouchWatch.swift`, compiled only in a Debug build), and it installs itself only when
 * [requested] is true, which only `frameTestMode` sets (the probe, in a debug build). It reports each touch here.
 *
 * It cannot change delivery: `cancelsTouchesInView`, `delaysTouchesBegan` and `delaysTouchesEnded` are false; it never sets a
 * state, so it stays "possible": it never begins, never recognises; it neither prevents another recogniser nor can be
 * prevented. Compose's recogniser cancels its touches for another only when that one is ongoing, "began" or "changed"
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

    /** From the Swift recogniser: a touch came down at ([x], [y]) in window points. */
    fun began(id: Long, x: Double, y: Double, atMillis: Long, active: Boolean, inInset: Boolean) {
        log.began(id, x, y, atMillis, active, inInset)
        onChange(log.text())
    }

    /** From the Swift recogniser: a touch ended or was cancelled; [recognizers] as "Class=state". */
    fun ended(id: Long, cancelled: Boolean, atMillis: Long, recognizers: List<String>) {
        log.ended(id, cancelled, atMillis, recognizers)
        onChange(log.text())
    }

    fun text(): String = log.text()

    internal fun resetForTests() {
        requested = false
        onChange = {}
        log = UiKitTouchLog()
    }
}
