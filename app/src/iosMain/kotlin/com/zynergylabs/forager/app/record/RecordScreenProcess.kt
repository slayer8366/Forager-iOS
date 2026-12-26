package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.frame.FrameSheet
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.record.ui.ExitNavigationContent
import com.zynergylabs.forager.app.record.ui.StopSheetContent
import com.zynergylabs.forager.app.record.ui.RecordProbe
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.waypoint.autoWaypointName
import com.zynergylabs.forager.app.waypoint.newWaypointId
import com.zynergylabs.forager.app.waypoint.phoneUses24HourClock
import platform.Foundation.NSDate
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970
import com.zynergylabs.forager.app.record.ui.installRecordScreenSlots
import com.zynergylabs.forager.app.recording.IosRecording
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSProcessInfo
import platform.UIKit.UIApplicationDidBecomeActiveNotification

/**
 * J's process-level parts on the frame (RECORD -340): made once, at the frame's first build, and kept for the process, as
 * the frame's own holder is. It opens the database, makes the recording holder (K's watches, the barometer) and the
 * screen's controller over them, and binds the controller to the frame:
 *
 * - J's messages go to the frame's message bar, on the main thread (the frame's rule); a bar about something that stopped
 *   stays until dismissed, the others take the bar's long time, each with a dismiss.
 * - The Stop sheet and "Exit navigation?" are shown in the frame's sheet host while the controller asks for them; a sheet
 *   closed by a swipe or the scrim counts as "Keep" (Android's dismiss of its sheet and dialog does the same).
 * - During a recording the frame's dot reads the recording's fixes (`IosRecording.fixes`, RECORD -319), the same fixes the
 *   way back is worked out from; between recordings the frame's own fixes feed it.
 * - The database and the abandoned-track sweep (W5) are the process's one ([ForagerDatabaseHolder], RECORD -346), the
 *   Journal's too.
 */
internal class RecordScreenProcess(private val frame: MapScreenState) {
    private val main = MainScope()
    private val work = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val ready = MutableStateFlow<RecordScreenController?>(null)
    val controller: StateFlow<RecordScreenController?> get() = ready

    /** The UI tests' record probe (the way back's layers, the hold's start): only under the frame's UI-test argument. */
    val probe: RecordProbe? =
        if (NSProcessInfo.processInfo.arguments.any { it == UI_TEST_ARGUMENT }) RecordProbe() else null

    /** Where the slots' taps run: the main thread, where the controller's prompts are raised. */
    val actions: CoroutineScope get() = main

    init {
        main.launch {
            // The process's one database and one sweep, shared with the Journal (RECORD -346, -348).
            val database = ForagerDatabaseHolder.of(frame.processStartEpochMillis)
            val repositories = database.repositories()
            val holder = IosRecording(repositories)
            lateinit var made: RecordScreenController
            made = RecordScreenController(
                recording = HolderRecordingControl(holder, repositories.tracks, IosAlerts.shared.watches::reportEnded),
                location = CoreLocationAccess(),
                notifications = AlertsNotificationAccess(IosAlerts.shared.authorization),
                abandoned = HolderAbandonedTracks(database),
                messages = FrameMessagePost(frame.messages, main) { made.onMessageAction(it) },
                flags = UserDefaultsOnceFlags(),
                settings = IosSettingsOpener,
                returnWatch = IosAlerts.shared.returnWatch,
                readTrack = { id -> repositories.tracks.getById(id) },
                scope = work,
                arrivalStamp = probe?.let { holdStamp(it) },
                // Step 6 piece (a1): the recording's Start and End, in the process's one database; ids Android's lowercase
                // UUIDs; names in the phone's time zone and 12/24-hour setting.
                waypointStore = RepositoryAutoWaypointStore(
                    tracks = repositories.tracks,
                    waypoints = repositories.waypoints,
                    clock = CurrentTimeProvider { epochMillisNowForWaypoints() },
                    idGenerator = ::newWaypointId,
                    names = { designation, at -> autoWaypointName(designation, at, NSTimeZone.localTimeZone, phoneUses24HourClock()) },
                ),
                waypointsSeen = probe?.waypoints,
            )
            // Forager back in front: an end that failed after a Stop is tried again (review S2, the owner's 2026-12-10
            // ruling). Kept for the process, as this object is.
            NSNotificationCenter.defaultCenter.addObserverForName(UIApplicationDidBecomeActiveNotification, `object` = null, queue = null) { _ ->
                made.appBecameActive()
            }
            bindSheets(made)
            bindDot(made, holder)
            ready.value = made
            made.start()
        }
    }

    /**
     * Under the UI tests' argument only: the record probe's stamp of when "Arrived" begins to be held, at system uptime (the
     * clock of UITouch.timestamp, which the UIKit touch watcher writes as each touch's down), read in the controller just
     * before the change that begins the hold (review of 2026-12-14, item 2), then shown by the probe on the main thread.
     */
    private fun holdStamp(probe: RecordProbe): ArrivalStamp = object : ArrivalStamp {
        override fun nowMillis(): Long = (NSProcessInfo.processInfo.systemUptime * 1000.0).toLong()

        override fun held(atMillis: Long) {
            main.launch { probe.heldAt(atMillis) }
        }
    }

    /** The two sheets follow the controller's state, on the main thread. */
    private fun bindSheets(controller: RecordScreenController) {
        var stopShown: FrameSheet? = null
        var exitShown: FrameSheet? = null
        var closing = false
        fun close(sheet: FrameSheet?) {
            if (sheet != null && frame.sheet.shown === sheet) {
                closing = true
                frame.sheet.dismiss()
                closing = false
            }
        }
        main.launch {
            controller.state.collect { s ->
                if (s.stopSheetShown && stopShown == null) {
                    val sheet = FrameSheet(onDismissed = { stopShown = null; if (!closing) controller.keepRecording() }) {
                        StopSheetContent(
                            frameColors(),
                            onStop = { main.launch { controller.confirmStop() } },
                            onKeep = { controller.keepRecording() },
                        )
                    }
                    stopShown = sheet
                    frame.sheet.show(sheet)
                } else if (!s.stopSheetShown && stopShown != null) {
                    val sheet = stopShown
                    stopShown = null
                    close(sheet)
                }
                if (s.exitPromptShown && exitShown == null) {
                    val sheet = FrameSheet(onDismissed = { exitShown = null; if (!closing) controller.keepNavigating() }) {
                        ExitNavigationContent(
                            frameColors(),
                            onExit = { controller.confirmExit() },
                            onKeep = { controller.keepNavigating() },
                        )
                    }
                    exitShown = sheet
                    frame.sheet.show(sheet)
                } else if (!s.exitPromptShown && exitShown != null) {
                    val sheet = exitShown
                    exitShown = null
                    close(sheet)
                }
            }
        }
    }

    /**
     * During a recording the dot reads the recording's fixes; when it ends, the dot goes back to whatever fed it before
     * (the frame's own fixes, or another owner's source), never to a source J did not take over (review S3).
     */
    private fun bindDot(controller: RecordScreenController, holder: IosRecording) {
        main.launch {
            var before: kotlinx.coroutines.flow.Flow<com.zynergylabs.forager.app.domain.LocationFix.Update>? = null
            var taken = false
            controller.state.map { it.isRecording }.distinctUntilChanged().collect { recording ->
                if (recording && !taken) {
                    before = frame.positionFixes
                    frame.usePositionFixes(holder.fixes)
                    taken = true
                } else if (!recording && taken) {
                    if (frame.positionFixes === holder.fixes) frame.usePositionFixes(before)
                    taken = false
                }
            }
        }
    }

    companion object {
        private var process: RecordScreenProcess? = null

        /** The process's one, made at the first call over the frame's one holder. Main thread only. */
        fun of(frame: MapScreenState): RecordScreenProcess = process ?: RecordScreenProcess(frame).also { process = it }
    }
}

/**
 * J at launch (RECORD -340; the frame's part 2): the process binding made over the frame's holder, and J's parts installed in
 * the process's slots. A later call (SwiftUI may build the view controller again) installs nothing more.
 */
fun installRecordScreen(frame: MapScreenState, slots: MapFrameSlots) {
    if (installed) return
    installed = true
    // The Journal's own UI tests seed a database and run the process's one sweep after seeding: J's W5 sweep at launch would
    // run it first, on the unseeded file (run 48509184545). J stays out of those launches only. The frame's test launches no
    // longer need this (review S3): J's card only fills an empty slot and only takes out its own, and the dot's source is
    // only taken over while J records and given back after.
    val arguments = NSProcessInfo.processInfo.arguments.map { it.toString() }
    if (UI_TEST_ARGUMENT in arguments && arguments.any { it in OTHER_PIECES_TEST_ARGUMENTS }) return
    val process = RecordScreenProcess.of(frame)
    installRecordScreenSlots(slots, process.controller, process.actions, process.probe, recordCardEvening())
}

private var installed = false

/** The frame's UI-test argument (`MapFrameLaunch.kt`'s probe argument), read here for J's own readout. */
private const val UI_TEST_ARGUMENT = "frame-ui-test"

/** The Journal's test argument under which J installs nothing (the Journal owns that launch's database and its one sweep). */
private val OTHER_PIECES_TEST_ARGUMENTS = setOf("journal-test")

/** The wall clock in ms, a waypoint's created time (Android's `SystemCurrentTimeProvider`). */
private fun epochMillisNowForWaypoints(): Long = (NSDate().timeIntervalSince1970 * 1_000.0).toLong()
