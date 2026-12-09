package com.zynergylabs.forager.app.alert

import com.zynergylabs.forager.app.data.ForagerRepositories
import com.zynergylabs.forager.app.domain.BackByWatch
import com.zynergylabs.forager.app.domain.ComputeReturnToStartUseCase
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.domain.ErrorLog
import com.zynergylabs.forager.app.domain.ReturnWatch
import com.zynergylabs.forager.app.domain.SundownPreferencesRepository
import com.zynergylabs.forager.app.domain.SundownWatch
import com.zynergylabs.forager.app.domain.model.Track
import com.zynergylabs.forager.app.domain.model.Waypoint
import com.zynergylabs.forager.app.recording.IosRecordingWatches
import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.SharedFlow
import platform.Foundation.NSDate
import platform.Foundation.NSLock
import platform.Foundation.timeIntervalSince1970

/**
 * The alerts' holder, as Android's `AppContainer` holds the watches (`AppContainer.kt:465` to `:474`, `:573` to `:599`):
 * one [ReturnWatch], one [SundownWatch] and one [BackByWatch] for the app, shared by the recording holder ([watches],
 * which begins, feeds, ticks and ends them), the screen (Return, Back by's set and clear, the lines), and the
 * notification centre's responses ([backByResponses]). Reports `docs/audits/2026-12-05-off-track-alert-ios.md` and
 * `docs/audits/2026-12-05-step2-alerts-ios.md`.
 *
 * The return watch reads [offTrackReminder] at each decision (step 2's screen sets it) and keeps its no-way-home-trail default. The sundown watch keeps its
 * `lastKnownLocation` and `wayHomeFor` defaults (none on iOS yet; a recording has live fixes) and reads [preferences].
 * The watches read tracks and waypoints from the database the recording holder [attach]es; before that a read fails and
 * the watch logs it (no arrival is judged), which only a watch begun with no database could meet.
 */
class IosAlerts(
    private val center: NotificationCenterPort,
    private val log: (String) -> Unit = { println("IosAlerts: $it") },
    private val clock: CurrentTimeProvider = CurrentTimeProvider { (NSDate().timeIntervalSince1970 * 1_000.0).toLong() },
    clockText: ClockText = SystemClockText,
    preferences: SundownPreferencesRepository = IosSundownPreferences(),
    /** Settings' "Off-track reminder" (step 2's screen), read at each off-track decision. */
    val offTrackReminder: IosOffTrackReminder = IosOffTrackReminder(),
) {
    @Volatile private var repositories: ForagerRepositories? = null

    /** The database the watches read tracks and waypoints from; the recording holder attaches its own. */
    fun attach(repositories: ForagerRepositories) {
        this.repositories = repositories
    }

    private val errorLog = ErrorLog { tag, message, error -> log("WARN $tag: $message ($error)") }

    private suspend fun readTrack(id: String): Result<Track?> =
        repositories?.tracks?.getById(id) ?: Result.failure(IllegalStateException("no database attached"))

    private suspend fun readWaypoint(id: String): Result<Waypoint?> =
        repositories?.waypoints?.getById(id) ?: Result.failure(IllegalStateException("no database attached"))

    // Built before the watches that read it; the Back by watch is declared below, and this runs only on a schedule.
    private lateinit var backByWatch: BackByWatch

    val wakeUps = IosWakeUpAlarms(center, clock, clockText, backByTrackId = { backByWatch.shown.value?.trackId })

    val delivery = IosAlertDelivery(center, clockText = clockText, backByScheduled = wakeUps::isScheduled)

    val returnWatch = ReturnWatch(ComputeReturnToStartUseCase(), delivery, isReminderOn = offTrackReminder::enabledNow)

    val sundown = SundownWatch(
        alertDelivery = delivery,
        clock = clock,
        preferences = preferences,
        readTrack = ::readTrack,
        readWaypoint = ::readWaypoint,
        // As Android's container (RECORD -844, -845): while returning, and once the return has ended by arrival.
        isReturning = returnWatch::arrivalJudgedFor,
        errorLog = errorLog,
        alarms = wakeUps,
    )

    val backBy: BackByWatch = BackByWatch(
        alertDelivery = delivery,
        clock = clock,
        readTrack = ::readTrack,
        readWaypoint = ::readWaypoint,
        isReturning = returnWatch::arrivalJudgedFor,
        errorLog = errorLog,
        alarms = wakeUps,
    ).also { backByWatch = it }

    val watches = IosRecordingWatches(returnWatch, delivery, sundown, backBy)

    /** Back by's actions, the tap and the screen's sheet (RECORD -321 Q9, -327 B). */
    val backByResponses = BackByResponses(backBy, wakeUps, center, clock, recordingTrackId = { watches.recordingTrackId })

    /** Taps on Back by's notification, for the screen's sheet: see [BackByResponses.taps]. */
    val backByTaps: SharedFlow<BackByTap> get() = backByResponses.taps

    /** Android cancels a recording's alerts at process start (`ForagerApplication.kt:61`). A pending Back by is kept (-327, A). */
    fun clearLeftAlerts() = delivery.removeRecordingAlerts()

    /** The centre's delegate, kept here because the centre holds it weakly (O2, RECORD -317). */
    val presenter = ForegroundAlertPresenter { action, identifier, trackId, at ->
        backByResponses.onResponse(action, identifier, trackId, at)
    }

    private val installLock = NSLock()
    private var installed = false

    /**
     * Once per process, at the app's start: the delegate (banner and sound in front, and the responses), Back by's
     * category with its two actions, and the clear of alerts a closed recording left (K's report sections 3.2 and 4; the
     * step-2 report 1.3). A later call does nothing, and says so (K's review, S1). For a tap or an action that launches
     * Forager to reach the delegate this must run before the app finishes launching: from the `App`'s `init()` (the
     * review's N2; the frame coder's file).
     */
    fun installAtLaunch() {
        installLock.lock()
        val first = try {
            !installed.also { installed = true }
        } finally {
            installLock.unlock()
        }
        if (!first) {
            log("installAtLaunch called again; the delegate and the launch clear were done at the first call, nothing done.")
            return
        }
        center.setDelegate(presenter)
        center.setCategories(setOf(backByCategory()))
        clearLeftAlerts()
    }

    /** The prompt and the facts for W7, for the screen (RECORD -313, U6). */
    val authorization: NotificationAuthorization = CenterNotificationAuthorization(center)

    companion object {
        /** The app's one instance, on the system's notification centre. */
        val shared: IosAlerts by lazy { IosAlerts(SystemNotificationCenter) }
    }
}
