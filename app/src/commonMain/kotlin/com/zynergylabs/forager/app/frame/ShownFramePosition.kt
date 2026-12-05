package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.FixFreshness
import com.zynergylabs.forager.app.domain.LOST_AFTER_MILLIS
import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.STALE_AFTER_MILLIS
import com.zynergylabs.forager.app.domain.fixFreshness
import com.zynergylabs.forager.app.domain.mayAct

/** How the dot is drawn (Android's `PositionLook`, with its stale dimming named). */
enum class FramePositionLook {
    /** A fix that may act, younger than `STALE_AFTER_MILLIS`. */
    PRECISE,

    /** The same fix, 30 s to 5 min old: drawn dimmed. */
    STALE,

    /** A coarse fix (over the accuracy threshold), with no precise one current. */
    APPROXIMATE,

    /** Nothing current: the newest fix there is, grey. */
    LAST_KNOWN,
}

/** What the dot shows: the fix it is drawn at and how. */
data class FramePosition(val fix: LocationFix.Update, val look: FramePositionLook)

/** The newest fix of each kind, as Android holds the gated fix and the approximate one apart. */
data class FrameFixes(val precise: LocationFix.Update? = null, val approximate: LocationFix.Update? = null) {
    fun with(update: LocationFix.Update): FrameFixes = if (update.provider.mayAct) copy(precise = update) else copy(approximate = update)
}

private fun LocationFix.Update.ageMillis(now: Long) = (now - timestampEpochMillis).coerceAtLeast(0L)
private fun LocationFix.Update.isLost(now: Long) = fixFreshness(ageMillis(now)) == FixFreshness.LOST

/**
 * Android's `shownPosition` (`ShownPosition.kt`), without the platform's own last known location, which this frame does
 * not read: a precise fix not lost, else a coarse one not lost, else the newer of the two as last known, else nothing.
 */
fun shownFramePosition(precise: LocationFix.Update?, approximate: LocationFix.Update?, nowEpochMillis: Long): FramePosition? {
    if (precise != null && !precise.isLost(nowEpochMillis)) {
        val stale = fixFreshness(precise.ageMillis(nowEpochMillis)) == FixFreshness.STALE
        return FramePosition(precise, if (stale) FramePositionLook.STALE else FramePositionLook.PRECISE)
    }
    if (approximate != null && !approximate.isLost(nowEpochMillis)) return FramePosition(approximate, FramePositionLook.APPROXIMATE)
    val newest = listOfNotNull(precise, approximate).maxByOrNull { it.timestampEpochMillis } ?: return null
    return FramePosition(newest, FramePositionLook.LAST_KNOWN)
}

/** How long until [shownFramePosition] next changes with nothing arriving, or null when it will not. */
fun millisUntilFramePositionChanges(precise: LocationFix.Update?, approximate: LocationFix.Update?, nowEpochMillis: Long): Long? {
    val times = buildList {
        precise?.let { add(STALE_AFTER_MILLIS - it.ageMillis(nowEpochMillis)); add(LOST_AFTER_MILLIS - it.ageMillis(nowEpochMillis)) }
        approximate?.let { add(LOST_AFTER_MILLIS - it.ageMillis(nowEpochMillis)) }
    }
    return times.filter { it > 0 }.minOrNull()
}
