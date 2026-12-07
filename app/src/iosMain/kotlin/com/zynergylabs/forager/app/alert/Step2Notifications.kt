package com.zynergylabs.forager.app.alert

import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationAction
import platform.UserNotifications.UNNotificationCategory
import platform.UserNotifications.UNNotificationInterruptionLevel
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger

/** One identifier for the three sundown alerts, so each replaces the last, as Android's one id 1003 does. */
const val SUNDOWN_NOTIFICATION_IDENTIFIER = "forager.sundown"

/** Back by's one identifier, scheduled or posted, as Android's id 1004: a new time replaces the last. */
const val BACK_BY_NOTIFICATION_IDENTIFIER = "forager.back-by"

/** Back by's category, carrying its two actions (RECORD -321 Q9: "Actions + tap opens sheet (Recommended)"). */
const val BACK_BY_CATEGORY_IDENTIFIER = "forager.back-by"
const val BACK_BY_ACTION_IM_BACK = "forager.back-by.im-back"
const val BACK_BY_ACTION_LATER = "forager.back-by.later"

/** What a Back by request carries, so an answer reaches the recording it is for, as Android's intent extra does. */
const val BACK_BY_USER_INFO_TRACK_ID = "trackId"
const val BACK_BY_USER_INFO_AT = "backByAtEpochMillis"

/**
 * Back by's category: "I'm back" and "+30 min", neither opening Forager (as Android's two service actions; Apple: "Avoid
 * providing an action that merely opens your app"). Registered with the centre at launch.
 */
fun backByCategory(): UNNotificationCategory = UNNotificationCategory.categoryWithIdentifier(
    BACK_BY_CATEGORY_IDENTIFIER,
    actions = listOf(
        UNNotificationAction.actionWithIdentifier(BACK_BY_ACTION_IM_BACK, BACK_BY_ACTION_IM_BACK_TITLE, 0uL),
        UNNotificationAction.actionWithIdentifier(BACK_BY_ACTION_LATER, BACK_BY_ACTION_LATER_TITLE, 0uL),
    ),
    intentIdentifiers = emptyList<String>(),
    options = 0uL,
)

/**
 * A step-2 notification's content: Android's words, the default sound, interruption level Active. Every one is ordinary on
 * iPhone, whatever `overridesSilence` says (RECORD -317: "With step 2, ordinary (Recommended)"; -321 Q3).
 */
fun ordinaryContent(title: String, body: String?): UNMutableNotificationContent = UNMutableNotificationContent().apply {
    setTitle(title)
    if (body != null) setBody(body)
    setSound(UNNotificationSound.defaultSound)
    setInterruptionLevel(UNNotificationInterruptionLevel.UNNotificationInterruptionLevelActive)
}

/**
 * Back by's request for [trackId] at [atEpochMillis]: title only, as Android's, its category, the track and the time in
 * `userInfo`. Delivered after [delayMillis] (a time-interval trigger: the moment set, not a clock time re-read later), or at
 * once when that is not positive.
 */
fun backByRequest(trackId: String, atEpochMillis: Long, delayMillis: Long, clock: ClockText): UNNotificationRequest {
    val content = ordinaryContent(backByTitle(clock.format(atEpochMillis)), null).apply {
        setCategoryIdentifier(BACK_BY_CATEGORY_IDENTIFIER)
        setUserInfo(mapOf<Any?, Any?>(BACK_BY_USER_INFO_TRACK_ID to trackId, BACK_BY_USER_INFO_AT to atEpochMillis.toString()))
    }
    val trigger = if (delayMillis > 0) UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(delayMillis / 1_000.0, repeats = false) else null
    return UNNotificationRequest.requestWithIdentifier(BACK_BY_NOTIFICATION_IDENTIFIER, content, trigger)
}
