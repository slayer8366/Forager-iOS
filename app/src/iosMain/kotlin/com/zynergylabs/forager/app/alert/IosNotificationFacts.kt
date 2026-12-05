package com.zynergylabs.forager.app.alert

import kotlinx.coroutines.suspendCancellableCoroutine
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusAuthorized
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusEphemeral
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNAuthorizationStatusProvisional
import platform.UserNotifications.UNNotificationSetting
import platform.UserNotifications.UNNotificationSettingDisabled
import platform.UserNotifications.UNNotificationSettingEnabled
import platform.UserNotifications.UNNotificationSettingNotSupported
import kotlin.coroutines.resume

/** Whether Forager may notify, as the iPhone reports it. [UNKNOWN] is a value this code does not know, never a guess. */
enum class NotificationPermission { NOT_ASKED, DENIED, ALLOWED, PROVISIONAL, EPHEMERAL, UNKNOWN }

/** One of the person's per-app notification settings. [UNKNOWN] as above. */
enum class NotificationSettingState { ENABLED, DISABLED, NOT_SUPPORTED, UNKNOWN }

/**
 * The facts the screen's W7 needs (RECORD -306; dispatch: "the facts they need (authorization, Focus status) are yours to
 * expose"). Focus status is not here: report 1.5, O4.
 *
 * [notificationsOff] is [NotificationPermission.DENIED] only: the person turned "Allow Notifications" off for Forager,
 * the state that matches Android's app-level switch (`areNotificationsEnabled`). With notifications allowed but some
 * styles turned off, the alert still reaches the person some way, so W7's "won't reach you" would not be true; those
 * settings are here for the screen to read, not folded in.
 */
data class NotificationFacts(
    val permission: NotificationPermission,
    val alerts: NotificationSettingState,
    val sound: NotificationSettingState,
    val lockScreen: NotificationSettingState,
) {
    val notificationsOff: Boolean get() = permission == NotificationPermission.DENIED
}

fun notificationPermissionOf(status: UNAuthorizationStatus): NotificationPermission = when (status) {
    UNAuthorizationStatusNotDetermined -> NotificationPermission.NOT_ASKED
    UNAuthorizationStatusDenied -> NotificationPermission.DENIED
    UNAuthorizationStatusAuthorized -> NotificationPermission.ALLOWED
    UNAuthorizationStatusProvisional -> NotificationPermission.PROVISIONAL
    UNAuthorizationStatusEphemeral -> NotificationPermission.EPHEMERAL
    else -> NotificationPermission.UNKNOWN
}

fun notificationSettingOf(setting: UNNotificationSetting): NotificationSettingState = when (setting) {
    UNNotificationSettingEnabled -> NotificationSettingState.ENABLED
    UNNotificationSettingDisabled -> NotificationSettingState.DISABLED
    UNNotificationSettingNotSupported -> NotificationSettingState.NOT_SUPPORTED
    else -> NotificationSettingState.UNKNOWN
}

/** The facts now; `null` when the centre gives no settings, which is said, not guessed. */
suspend fun readNotificationFacts(center: NotificationCenterPort = SystemNotificationCenter): NotificationFacts? =
    suspendCancellableCoroutine { continuation ->
        center.settings { settings ->
            continuation.resume(
                settings?.let {
                    NotificationFacts(
                        permission = notificationPermissionOf(it.authorizationStatus),
                        alerts = notificationSettingOf(it.alertSetting),
                        sound = notificationSettingOf(it.soundSetting),
                        lockScreen = notificationSettingOf(it.lockScreenSetting),
                    )
                },
            )
        }
    }

/**
 * The system's notification prompt, for the screen to call at the first Record (the owner, RECORD -305 answer 4: "First
 * Record (your ruling)"). Alerts and sound, nothing else. `true` when allowed; an error is logged and reads as not allowed.
 */
suspend fun requestNotificationPermission(
    center: NotificationCenterPort = SystemNotificationCenter,
    log: (String) -> Unit = { println("IosNotificationFacts: $it") },
): Boolean = suspendCancellableCoroutine { continuation ->
    center.requestAuthorization(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, error ->
        if (error != null) log("WARN the notification prompt failed: ${error.domain} ${error.code} ${error.localizedDescription}")
        continuation.resume(granted)
    }
}

/**
 * The seam the record screen (J) builds against and fakes in its tests (RECORD -313, U6): the prompt at the first Record,
 * and the facts for W7. Nothing for W6: the app cannot see the silent switch or a Focus (report 1.5, O4), and W6 is shown
 * once whatever they are, which is the screen's memory, not a platform fact.
 */
interface NotificationAuthorization {
    /** The system prompt; `true` when allowed. Asked again after an answer, iOS shows nothing and returns that answer. */
    suspend fun request(): Boolean

    /** The facts now; `null` when the centre gives none. */
    suspend fun current(): NotificationFacts?
}

/** [NotificationAuthorization] on a [NotificationCenterPort], the app's being [SystemNotificationCenter]. */
class CenterNotificationAuthorization(private val center: NotificationCenterPort) : NotificationAuthorization {
    override suspend fun request(): Boolean = requestNotificationPermission(center)
    override suspend fun current(): NotificationFacts? = readNotificationFacts(center)
}
