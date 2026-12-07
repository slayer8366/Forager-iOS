package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What later pieces plug into the frame (pre-builds: the map frame's section 5; part 2's section 1). Every slot draws nothing
 * until it is filled, and each can be set after launch (main thread): the process has one, `mapFrameSlots()` on iOS.
 */
class MapFrameSlots(
    clusterPill: (@Composable (onLeftSide: Boolean) -> Unit)? = null,
    topCard: (@Composable () -> Unit)? = null,
    mapLayers: (@Composable () -> Unit)? = null,
    eveningLines: (@Composable () -> Unit)? = null,
    quickSettings: FrameQuickSettings? = null,
    journal: (@Composable (contentPadding: PaddingValues) -> Unit)? = null,
    landscapeClusterPill: (@Composable (onLeftSide: Boolean) -> Unit)? = null,
) {
    /** Under the cluster's buttons, inside its container (-305 Q1, "In the cluster"): Record above Return. */
    var clusterPill by mutableStateOf(clusterPill)

    /** Inside the strip's card, under a 1 dp line (Android's portrait navigation info). */
    var topCard by mutableStateOf(topCard)

    /**
     * The pill turned sideways for the landscape L (part 2's pre-build 2; Android's `landscapePill`), under the bar, its
     * outer end flush with the bar's outer edge: Record under the bar's column, Return inboard.
     */
    var landscapeClusterPill by mutableStateOf(landscapeClusterPill)

    /** Map layers above the base style and below the position dot (the way back's line): MapLibre Compose layer content. */
    var mapLayers by mutableStateOf(mapLayers)

    /** Step 2 (-321): the evening lines, under the position line inside the strip. */
    var eveningLines by mutableStateOf(eveningLines)

    /** Step 2 (-321 Q4, Q5): the strip's 36 pt three-dot button and the panel it opens; no button while null. */
    var quickSettings by mutableStateOf(quickSettings)

    /**
     * Step 4 (-338 Q1): the Journal page's content, under its title. [contentPadding] holds the safe area's sides and the
     * room above the tab bar, so a list may scroll under the bar's edge and still end above it.
     */
    var journal by mutableStateOf(journal)
}

/** The three-dot button's label and mark, and what its panel holds (-321 Q4 "A panel, as Android"). */
class FrameQuickSettings(
    /** VoiceOver's label; Android's is "Quick settings" (`MapQuickSettings.kt:145`), ", Back by set" added while one is. */
    val label: () -> String = { "Quick settings" },
    /** A dot at the button's corner (Android's, while a Back by time is set). */
    val marked: () -> Boolean = { false },
    val content: @Composable FrameQuickSettingsScope.() -> Unit,
)

/** What the panel's content may do: close the panel. It stays open after a choice otherwise, as Android's. */
interface FrameQuickSettingsScope {
    fun close()
}
