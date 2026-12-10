package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Forager's look (-245 "Forager look, iPhone behaviour"): Android's colours, read from its `ui/theme/Color.kt`, `Theme.kt`
 * and `ui/map/MapChrome.kt` at pre-main 2e4199692. Light or dark by Night Mode (System Default follows the phone).
 */
@Immutable
data class FrameColors(
    /** `navigationBarContainerColor()`: the colour of every piece of map chrome. */
    val chrome: Color,
    val onChrome: Color,
    /** Secondary text on chrome (`onSurfaceVariant`). */
    val onChromeVariant: Color,
    /** The hairline (`MAP_ICON_STACK_BORDER_COLOR_*`). */
    val hairline: Color,
    val primary: Color,
    /** The selected tab's indicator (Android's moss green container). */
    val indicator: Color,
    /** An opaque page (`surface`). */
    val page: Color,
    val onPage: Color,
    val dark: Boolean,
)

/** Map chrome at 80% over the map (`MAP_CHROME_OVER_MAP_ALPHA`). */
const val CHROME_OVER_MAP_ALPHA = 0.8f

/** The cluster container at 0.6 and its children at 0.5 composite to 0.8 (`MapChrome.kt:135`, `:138`). */
const val CLUSTER_CONTAINER_ALPHA = 0.6f
const val CLUSTER_CHILD_ALPHA = 0.5f

/** Android's 48 dp minimum, above Apple's 44 pt. */
val MIN_TOUCH = 48.dp

private val LIGHT = FrameColors(
    chrome = Color(0xFFF4EFE2),
    onChrome = Color(0xFF3B2E24),
    onChromeVariant = Color(0xFF5B5347),
    hairline = Color(0xFF3B2E24).copy(alpha = 0.4f),
    primary = Color(0xFF2E5339),
    indicator = Color(0xFFD9E8D2),
    page = Color(0xFFFAF8F3),
    onPage = Color(0xFF3B2E24),
    dark = false,
)

private val DARK = FrameColors(
    chrome = Color(0xFF202020),
    onChrome = Color.White,
    onChromeVariant = Color(0xFFCFC9BE),
    hairline = Color.White.copy(alpha = 0.4f),
    primary = Color(0xFFA8CBA0),
    indicator = Color(0xFF3D5A40),
    page = Color(0xFF1B1B1B),
    onPage = Color(0xFFEDE3D0),
    dark = true,
)

/**
 * The look the app draws in, given by Night Mode's root (`night/NightModeRoot.kt`, RECORD -331, -336): `true` dark, `false`
 * light, `null` (no root above, as in a test of one piece) the phone's own appearance.
 */
val LocalFrameDark = compositionLocalOf<Boolean?> { null }

/** The frame's colours for Night Mode's look ([LocalFrameDark]), or the phone's when no root gives one. */
@Composable
fun frameColors(): FrameColors = frameColorsFor(LocalFrameDark.current ?: isSystemInDarkTheme())

internal fun frameColorsFor(dark: Boolean): FrameColors = if (dark) DARK else LIGHT

/**
 * Takes every touch inside this element so none reaches the map beneath (Android's `Surface` does the same). Without it a
 * touch between two buttons, on a container's own fill, would move the map.
 */
fun Modifier.keepsTouches(): Modifier = pointerInput(Unit) {
    awaitEachGesture { awaitFirstDown(requireUnconsumed = false) }
}
