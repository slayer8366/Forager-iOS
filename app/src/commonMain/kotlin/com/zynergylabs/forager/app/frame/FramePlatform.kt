package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.LocationFix
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Location authorization as the frame needs it. */
enum class FrameLocationStatus { NOT_DETERMINED, ALLOWED, DENIED, RESTRICTED }

/** What the frame needs from the platform; the iOS side is `IosFramePlatform`. */
interface FramePlatform {
    val locationStatus: StateFlow<FrameLocationStatus>

    /** Shows the system's While Using prompt when the status is not determined; nothing otherwise. */
    fun requestLocation()

    /** The frame's own fixes: only while the app is in front and location is allowed. */
    fun foregroundFixes(): Flow<LocationFix>

    /** In landscape, whether the Dynamic Island (the camera) is on the screen's left; null when not known. */
    fun islandOnLeft(): Boolean? = null

    /**
     * The window's safe-area top as UIKit gives it, in pt; null when not known. In landscape Compose's safe drawing insets
     * report 18 pt there (run 48128026825's probe: Compose 18, UIKit 0) where iPhone shows no status bar and nothing is drawn.
     */
    fun safeTopPt(): Float? = null

    /** The platform's sea-level conversion for showing a height; none by default, so a missing one shows the fix's own. */
    val seaLevel: com.zynergylabs.forager.app.domain.SeaLevelConverter get() = com.zynergylabs.forager.app.domain.NoSeaLevelConverter

    /** The region's unit for lengths (RECORD -348); Android's default, imperial, when not known. */
    val distanceUnit: com.zynergylabs.forager.app.journal.DistanceUnit get() = com.zynergylabs.forager.app.journal.DistanceUnit.MILES
}

/** Android's words for a locate that cannot centre (`MapControlToasts.kt`). */
const val LOCATE_DENIED_TEXT = "Location permission denied. Can't center on your position."
const val LOCATE_UNAVAILABLE_TEXT = "Couldn't determine your location."

/** Android's words for no sensor in the strip (`AvailabilityMapControlsUi.kt:556`) and for no fix (`NavigationHudText.kt:38`). */
const val STRIP_NO_COMPASS_TEXT = "Compass unavailable"
const val STRIP_NO_FIX_TEXT = "Location services unavailable"
