package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.flow.Flow

/** The tab bar's destinations (-245: the first release's bar shows Maps, Journal and Tools). */
enum class FrameTab(val label: String, val icon: FrameIcon, val tag: String) {
    MAPS("Maps", FrameIcon.MAP, "frame.tab.maps"),
    JOURNAL("Journal", FrameIcon.JOURNAL, "frame.tab.journal"),
    TOOLS("Tools", FrameIcon.TOOLS, "frame.tab.tools"),
}

/**
 * The cluster's user-set state (Android's `MapIconClusterPositionState`): side and height per orientation, kept in [store]
 * across restarts; minimised only while the process runs.
 */
class ClusterState(private val store: ClusterPlacementStore) {
    private var portrait by mutableStateOf(store.read(landscape = false) ?: ClusterPlacement())
    // In landscape the L starts on the screen's left (RECORD -363, "As Android today: same in both rotations"; Android's
    // default punch-hole side is that same left since its -956); the stored side is the screen's (`clusterScreenLeft`).
    private var landscape by mutableStateOf(store.read(landscape = true) ?: ClusterPlacement(onLeft = true))
    var isMinimised by mutableStateOf(false)

    fun placement(landscape: Boolean): ClusterPlacement = if (landscape) this.landscape else portrait

    /** Sets the placement; [keep] writes it to the store (at the end of a drag, as Android stores on `settledCount`). */
    fun setPlacement(landscape: Boolean, placement: ClusterPlacement, keep: Boolean) {
        if (landscape) this.landscape = placement else portrait = placement
        if (keep) store.write(landscape, placement)
    }
}

/**
 * The map screen's state holder (pre-build section 5): one per process (on iOS `FrameProcess` makes it once and hands
 * it to every build of the view controller), kept above the tabs, so nothing the person set is lost by a tab change or a
 * rebuild (field rule 5). Main thread only, like [FrameMessages] and [FrameSheetHost]. It does not hold the recording; J's state does, and plugs into this.
 */
class MapScreenState(
    placementStore: ClusterPlacementStore,
    /** Wall-clock milliseconds, for the dot's freshness. */
    private val nowEpochMillis: () -> Long,
    /**
     * When this process started, captured once at launch by `MainViewController()` (RECORD -319, the planner's launch
     * ruling): J's abandoned-track sweep reads it, so a track left open by an earlier process is told from this one's.
     */
    val processStartEpochMillis: Long,
    /** The share seam (part 2's pre-build 1.5): step 4 shares a GPX file through it. */
    val share: FrameShare = NoFrameShare,
) {
    val messages = FrameMessages()
    val sheet = FrameSheetHost()
    var tab by mutableStateOf(FrameTab.MAPS)
    var isFullscreen by mutableStateOf(false)
    val cluster = ClusterState(placementStore)

    internal var fixes by mutableStateOf(FrameFixes())
        private set
    internal var clockMillis by mutableLongStateOf(nowEpochMillis())
        private set

    /** Whether the camera follows the dot (Android's TRACKING): from the first fix until the person moves the map. */
    var isFollowing by mutableStateOf(true)
        internal set

    /**
     * The live height for the strip's altitude readout, in metres; null shows Android's "Alt unavailable". The frame has
     * no height of its own; a piece with one sets it (main thread).
     */
    var altitudeMeters: Double? by mutableStateOf(null)

    /** The unit the strip's altitude is written in: the region's on iPhone (RECORD -348), set by the frame from its platform. */
    var distanceUnit by mutableStateOf(com.zynergylabs.forager.app.journal.DistanceUnit.MILES)

    /** Whether the three-dot button's panel is open (part 2's pre-build 1.2). */
    var isQuickSettingsOpen by mutableStateOf(false)

    /**
     * Step 5, piece B: told when the selected tab is tapped again (the tab bar's or the rail's); the Tools tab's goes back to
     * the Tools page (-409; the iPhone's tab habit). Maps' and Journal's re-taps: no ruling, so nothing installs for them.
     */
    var onTabReselected: (FrameTab) -> Unit = {}

    /** A tap on [tab] in the tab bar or the rail: fullscreen and the quick settings close, as before; then select, or re-tap. */
    fun tapTab(tab: FrameTab) {
        isFullscreen = false
        isQuickSettingsOpen = false
        if (this.tab == tab) onTabReselected(tab) else this.tab = tab
    }

    /**
     * Tools' "Offline Maps" (-409 Q5, "Jump to Journal's Offline maps"): [showPart] puts the Journal on its Offline maps part,
     * then the Journal tab is selected; the Tools tab is left as it was. A Journal that is not installed is logged.
     */
    fun jumpToJournal(showPart: () -> Boolean) {
        if (!showPart()) println("FRAME: no Journal to show Offline maps on; the Journal tab is shown as it is")
        tab = FrameTab.JOURNAL
    }

    /** Layout edges the UI tests' probe reads, in px; written by the frame as it lays out. */
    internal val readout = FrameLayoutReadout()

    /** Android zooms in once, at the first position (`LiveLocationPuck.kt`); kept for the process. */
    internal var zoomedToPosition = false

    /**
     * Each Locate the frame acts on, counted, so a Locate while already following is still a new request (Android's Locate sets
     * TRACKING again whether or not it was on, `MapLocationDot.kt:90`); the camera's effects bring the camera to the dot on each.
     */
    var locateRequests by mutableStateOf(0)
        private set

    /** Locate allowed: follow on, and a new request. */
    fun requestLocate() {
        isFollowing = true
        locateRequests++
    }

    /** The first-zoom race's UI tests only (debug, under the probe): no measure of the dot for this long after the first fix. */
    internal var followTestHoldMeasureMillis: Long? = null

    /** The first-zoom race's UI tests only: whether the hold above kept the dot from being measured (the probe's `measureHeld`). */
    internal var followTestMeasureHeld = false

    /** The first-zoom race's UI tests only (debug, under the probe): this many recentres cancelled as the map can cancel them. */
    internal var followTestCancelRecentres = 0

    /** The dot's fix and look, by Android's rule ([shownFramePosition]). */
    val position: State<FramePosition?> = derivedStateOf { shownFramePosition(fixes.precise, fixes.approximate, clockMillis) }

    internal var positionFixes: Flow<LocationFix.Update>? by mutableStateOf(null)
        private set

    /**
     * Feeds the dot from [fixes] (J's newest kept fix), so the dot and the way back's line come from the same fixes; null
     * returns to the frame's own foreground fixes. The fixes held so far are kept.
     */
    fun usePositionFixes(fixes: Flow<LocationFix.Update>?) {
        positionFixes = fixes
    }

    internal fun accept(update: LocationFix.Update) {
        fixes = fixes.with(update)
        tick()
    }

    internal fun tick() {
        clockMillis = nowEpochMillis()
    }

    internal fun millisUntilPositionChanges(): Long? =
        millisUntilFramePositionChanges(fixes.precise, fixes.approximate, nowEpochMillis())
}

/** Where things were laid out, in px, for the UI tests' probe only. */
internal class FrameLayoutReadout {
    var sheetTopPx by mutableStateOf(-1f)
    var quickSettingsWidthPx by mutableStateOf(-1f)
    var quickSettingsHitWidthPx by mutableStateOf(-1f)
    var quickSettingsHeightPx by mutableStateOf(-1f)
    var quickSettingsBottomPx by mutableStateOf(-1f)
    var quickSettingsRightPx by mutableStateOf(-1f)
    var journalContentBottomPx by mutableStateOf(-1f)
    /** Which fill the strip is drawn in: "chrome" (portrait) or "pill" (landscape, Android's lighter shade). */
    var stripShade by mutableStateOf("")
    /** How many times the message bar's Dismiss took a touch: the UI tests' evidence that a tap reached its handler. */
    var messageDismissTaps by mutableStateOf(0)
    /** The readout line's measures, in pt, for the UI tests to apply Android's fit rule to (`StripReadoutLine`). */
    var stripFit by mutableStateOf("")
    /**
     * True only under the UI tests' probe: the readings above that cost work are made only then (the review's S4). State, so
     * turning it on after the first composition recomposes the readers (app 48508894325: on a still map nothing else did).
     */
    var probing by mutableStateOf(false)
    /** The first-zoom reading (2026-12-20), only while probing: the follow's last steps and the style's load events. */
    var followTrace by mutableStateOf("")
    var styleTrace by mutableStateOf("")
    /** The credit's showings (P6a's map test after app 50927169882), only while probing: the probe's `credit=`. */
    val creditTrace = CreditTrace()
    /** The UIKit touch watcher's text (test mode only, `UiKitTouchWatch` on iOS): joins the probe's touch line. */
    var uikitTouches by mutableStateOf("")
    /** The sheet host's last touch, scrim or sheet and how it ended (the review's S2); only while probing. */
    var sheetTouchLog: androidx.compose.runtime.MutableState<String>? = null
}
