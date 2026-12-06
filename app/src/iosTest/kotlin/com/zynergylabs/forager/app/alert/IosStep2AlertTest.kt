package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.domain.Alert
import com.zynergylabs.forager.app.domain.AlertKind
import com.zynergylabs.forager.app.domain.SundownAlertDetail
import com.zynergylabs.forager.app.domain.WalkBack
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest

/**
 * The sundown alerts on the simulator (step-2 dispatch; report `docs/audits/2026-12-05-step2-alerts-ios.md`, 1.7): each
 * kind posts one ordinary request under one identifier with Android's words, `overridesSilence = true` included (RECORD
 * -317). The clock is a fixed one so the words can be read exactly. Prints STEP2 lines.
 */
class IosStep2AlertTest {

    private val center = RecordingNotificationCenter()
    private val clock = ClockText { millis ->
        when (millis) {
            SUNSET -> "7:12 PM"
            START_BY -> "4:42 PM"
            else -> "?$millis"
        }
    }
    private val delivery = IosAlertDelivery(center, clockText = clock)

    private fun sundown(kind: AlertKind, walkBack: WalkBack, decidedAt: Long? = START_BY - 60_000L) =
        Alert(kind, overridesSilence = true, sundown = SundownAlertDetail(SUNSET, walkBack, START_BY, decidedAtEpochMillis = decidedAt))

    private fun posted(alert: Alert): UNNotificationRequest {
        delivery.deliver(alert)
        val request = center.added.last()
        println("STEP2 ${alert.kind} ${alert.sundown?.walkBack}: id=${request.identifier}, title=${request.content.title}, body=${request.content.body}, level=${request.content.interruptionLevel}")
        assertEquals(SUNDOWN_NOTIFICATION_IDENTIFIER, request.identifier, "one identifier for all three, each replacing the last")
        assertEquals(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive, request.content.interruptionLevel, "ordinary (RECORD -317)")
        assertNotNull(request.content.sound, "the default sound")
        assertNull(request.trigger, "posted at once")
        return request
    }

    @Test
    fun theHeadsUpWithAMeasuredWalkBackPostsAndroidsWordsAsAnOrdinaryNotification() {
        val request = posted(sundown(AlertKind.HEADS_UP, WalkBack.About(90 * MINUTE)))
        assertEquals("Sunset at 7:12 PM", request.content.title)
        assertEquals("The walk back the way you came is about 1 h 30. To finish it before dark, start by 4:42 PM.", request.content.body)
    }

    @Test
    fun theLeaveByWithAThinEstimateSaysAtLeastAndAtTheLatest() {
        val request = posted(sundown(AlertKind.LEAVE_BY, WalkBack.AtLeast(45 * MINUTE)))
        assertEquals("Sunset at 7:12 PM", request.content.title)
        assertEquals("The walk back is at least 45 min. To finish it before dark, start by 4:42 PM at the latest.", request.content.body)
    }

    @Test
    fun aStartByTimeAlreadyGoneIsNeverNamed() {
        val late = START_BY + 2 * MINUTE
        assertEquals(
            "The walk back the way you came is about 1 h. Start back now to finish before dark.",
            posted(sundown(AlertKind.LEAVE_BY, WalkBack.About(60 * MINUTE), decidedAt = late)).content.body,
        )
        assertEquals(
            "The walk back is at least 2 h 05. Start back now to finish before dark.",
            posted(sundown(AlertKind.LEAVE_BY, WalkBack.AtLeast(125 * MINUTE), decidedAt = late)).content.body,
        )
    }

    @Test
    fun anUnknownWalkBackSaysSoAndNothingAboutGettingBack() {
        assertEquals("The walk back is unknown.", posted(sundown(AlertKind.HEADS_UP, WalkBack.Unknown)).content.body)
    }

    @Test
    fun theSunsetAlertHasItsOwnWords() {
        val request = posted(sundown(AlertKind.SUNSET, WalkBack.About(30 * MINUTE)))
        assertEquals("The sun has set", request.content.title)
        assertEquals("Light is going now.", request.content.body)
    }

    @Test
    fun aSundownAlertWithNoDetailSaysTheWalkBackIsUnknown() {
        val request = posted(Alert(AlertKind.LEAVE_BY, overridesSilence = true))
        assertEquals("Sundown alert", request.content.title)
        assertEquals("The walk back is unknown.", request.content.body)
    }

    @Test
    fun walkingTimesRoundUpToTheMinuteInAndroidsForm() {
        assertEquals("45 min", formatWalkDuration(44 * MINUTE + 1_000L))
        assertEquals("1 h", formatWalkDuration(60 * MINUTE))
        assertEquals("1 h 30", formatWalkDuration(90 * MINUTE))
        assertEquals("2 h 05", formatWalkDuration(125 * MINUTE))
        assertEquals("1 min", formatWalkDuration(1L))
    }

    @Test
    fun theIPhonesOwnClockFormatGivesATime() {
        val text = SystemClockText.format(SUNSET)
        println("STEP2 the simulator's short time for $SUNSET: $text")
        assertTrue(text.isNotBlank() && text.any { it.isDigit() })
    }

    private companion object {
        const val MINUTE = 60_000L
        const val SUNSET = 1_790_000_000_000L
        const val START_BY = SUNSET - 150 * MINUTE
    }
}
