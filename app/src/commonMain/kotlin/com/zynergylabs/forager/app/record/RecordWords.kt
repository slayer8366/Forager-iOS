package com.zynergylabs.forager.app.record

/**
 * Every word the record screen shows or speaks (dispatch 2026-12-05-record-screen-ios). W1 to W7 and P are the planner's
 * drafts approved by the owner as written (RECORD -306: "Approved as written"), W6 and W7 widened since (RECORD -323);
 * the rest are Android's own, named where they come from. Nothing here is reworded: a change is a new ruling.
 */
object RecordWords {
    /** W1, the button that opens Forager's page in Settings. */
    const val W1_SETTINGS = "Settings"

    /** W2, Location Services off for the whole iPhone. No button: Forager's page in Settings cannot fix it. */
    const val W2_SERVICES_OFF =
        "Location Services is off on this iPhone. Turn it on in Settings > Privacy & Security, then tap Record again."

    /** W3, restricted (a parent's or an organisation's setting). No button. */
    const val W3_RESTRICTED = "Location is restricted on this iPhone, so Forager can't record a track."

    /** W4, Precise Location declined at the one-time prompt. With [W1_SETTINGS]. */
    const val W4_PRECISE_DECLINED =
        "Recording needs Precise Location. Turn it on for Forager in Settings, then tap Record again."

    /** W5, on the next launch after a recording the process did not end (owner: "Keep W5 as approved", RECORD -313). */
    const val W5_CLOSED_DURING_RECORDING = "Recording stopped when Forager was closed. Your track up to then is in Journal."

    /**
     * W6, once at the first recording on this iPhone (owner: "Once now, line in step 2", RECORD -313). Widened to all of
     * Forager's alerts by the owner (RECORD -323), superseding -306's words.
     */
    const val W6_SILENCED_OR_FOCUS = "If your iPhone is silenced or in a Focus, Forager's alerts may not be heard or felt."

    /** W7, at each recording's start while Forager's notifications are off. Widened by the owner (RECORD -323). */
    const val W7_NOTIFICATIONS_OFF = "Notifications are off for Forager, so its alerts won't reach you while Forager isn't on screen."

    /**
     * P, the one-time precise prompt's reason line. The same text is the Info.plist's value for [PRECISE_PURPOSE_KEY]
     * (`iosApp/project.yml`), which is what the system shows; app.yml checks the two agree.
     */
    const val P_PRECISE_PURPOSE = "Forager needs your precise location to record your track and show you the way back."

    /** The key under `NSLocationTemporaryUsageDescriptionDictionary` whose value is [P_PRECISE_PURPOSE]. */
    const val PRECISE_PURPOSE_KEY = "RecordTrack"

    /** Android's, refused at the tap (`strings.xml`, `track_recording_needs_location`). With [W1_SETTINGS]. */
    const val NEEDS_LOCATION = "Track recording needs location access."

    /** Android's, the permission lost during a walk (`TrackRecordingConstants.kt`; the owner: "Use it as written"). */
    const val LOCATION_LOST =
        "Recording stopped because Forager can't use your location. Allow location for Forager in your phone's Settings, then tap Record again."

    /** Android's, a start that failed (`TrackRecordingViewModel.kt:527`, Forager pre-main b9f839ca4; review S1). */
    const val COULD_NOT_START = "Couldn't start recording."

    /** Android's, Record while a recording runs that this screen does not show (`strings.xml:10`, `TrackRecordingViewModel.kt:483`). */
    const val ALREADY_RECORDING = "Forager is already recording a track. Stop it before starting another."

    /**
     * A Stop whose track end could not be written, after one more try at once (review S2; the owner's ruling of 2026-12-10,
     * "Tell me, on both phones", with these words exactly). Shown once for that track; Android shows the same.
     */
    const val END_NOT_SAVED = "Couldn't save the end of your track. It will be saved the next time Forager opens."

    /** Android's sheet (Forager `record-stop-confirm`, `strings.xml`; RECORD -305 answer 2, Forager -2288). */
    const val SHEET_STOP = "Stop recording"
    const val SHEET_KEEP = "Keep recording"

    /** Android's spoken title of the sheet, never drawn (`strings.xml:40`, `stop_recording_sheet_pane_title`; RECORD -2296). */
    const val SHEET_PANE_TITLE = "Stop recording?"

    /** Android's prompt (Forager `strings.xml`; RECORD -305 answer 3, Forager -2293: the return only). */
    const val EXIT_TITLE = "Exit navigation?"
    const val EXIT_TEXT = "Your track will keep recording."
    const val EXIT_CONFIRM = "Exit"
    const val EXIT_KEEP = "Keep navigating"

    /** VoiceOver labels, Android's (`TrailheadControls.kt`, `ReturnControlText.kt`). */
    const val LABEL_START = "Start recording track"
    const val LABEL_STOP = "Stop recording track"
    const val LABEL_RETURN_NOT_RECORDING = "Return to vehicle — start recording first"
    const val LABEL_RETURN_WAITING = "Recording — waiting for a fix to compute the way back"
    const val LABEL_STOP_NAVIGATING = "Stop navigating"

    /** The navigation display's words, Android's (`NavigationHudText.kt`, `AvailabilityMapControlsUi.kt`). */
    const val ARRIVED = "Arrived"
    const val COMPASS_UNAVAILABLE = "Compass unavailable"
    const val ROUTE_UNAVAILABLE = "Unable to calculate route"
    const val ELEVATION_UNAVAILABLE = "elevation diff. unavailable"
}
