package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.data.ForagerDatabaseHolder
import com.zynergylabs.forager.app.frame.FrameMessage
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameSheet
import com.zynergylabs.forager.app.frame.MapFrameSlots
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.record.ui.ExitNavigationContent
import com.zynergylabs.forager.app.record.ui.StopSheetContent
import com.zynergylabs.forager.app.record.ui.installRecordSlots
import com.zynergylabs.forager.app.record.ui.syncTopCard
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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
import platform.Foundation.NSProcessInfo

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

    /** The UI tests' readout of the way back's layers: only under the frame's UI-test argument. */
    val probe: MutableStateFlow<String>? =
        if (NSProcessInfo.processInfo.arguments.any { it == UI_TEST_ARGUMENT }) MutableStateFlow("atReturn=0;ahead=0") else null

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
                recording = HolderRecordingControl(holder),
                location = CoreLocationAccess(),
                notifications = AlertsNotificationAccess(IosAlerts.shared.authorization),
                abandoned = HolderAbandonedTracks(database),
                messages = MessagePost { item -> main.launch { post(item) { made.onMessageAction(it) } } },
                flags = UserDefaultsOnceFlags(),
                settings = IosSettingsOpener,
                returnWatch = IosAlerts.shared.returnWatch,
                readTrack = { id -> repositories.tracks.getById(id).getOrNull() },
                scope = work,
            )
            bindSheets(made)
            bindDot(made, holder)
            ready.value = made
            made.start()
        }
    }

    private fun post(item: MessageItem, onAction: (MessageAction) -> Unit) {
        val action = item.action
        frame.messages.post(
            FrameMessage(
                text = item.text,
                actionLabel = item.buttonLabel,
                onAction = action?.let { { onAction(it) } },
                withDismiss = true,
                duration = if (item.staysUntilDismissed) FrameMessageDuration.UNTIL_DISMISSED else FrameMessageDuration.LONG,
            ),
        )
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

    /** During a recording the dot reads the recording's fixes; otherwise the frame's own. */
    private fun bindDot(controller: RecordScreenController, holder: IosRecording) {
        main.launch {
            controller.state.map { it.isRecording }.distinctUntilChanged().collect { recording ->
                frame.usePositionFixes(if (recording) holder.fixes else null)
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
    // The frame's and the Journal's own UI tests own what J would touch (their test cards and slots, the dot's no-fix source,
    // the Journal's seeded database and its one sweep): J stays out of those launches, as step 2 and the Journal do
    // (run 48509184545: the frame's rail tests found no top card, the Journal's test found its sweep run before its seeding).
    val arguments = NSProcessInfo.processInfo.arguments.map { it.toString() }
    if (UI_TEST_ARGUMENT in arguments && arguments.any { it in OTHER_PIECES_TEST_ARGUMENTS }) return
    val process = RecordScreenProcess.of(frame)
    val card = installRecordSlots(slots, process.controller, process.actions, process.probe, recordCardEvening())
    // The card follows the display, on the main thread: in `topCard` only while it is up (the planner, after part 2).
    process.actions.launch {
        process.controller.filterNotNull().first().navigationShownFlow().collect { shown -> syncTopCard(slots, card, shown) }
    }
}

private var installed = false

/** The frame's UI-test argument (`MapFrameLaunch.kt`'s probe argument), read here for J's own readout. */
private const val UI_TEST_ARGUMENT = "frame-ui-test"

/** The frame's and the Journal's test arguments under which J installs nothing (they own the slots or the database). */
private val OTHER_PIECES_TEST_ARGUMENTS = setOf(
    "frame-test-slots", "frame-test-top-card", "frame-test-tall-top-card", "frame-no-fix", "journal-test",
)
