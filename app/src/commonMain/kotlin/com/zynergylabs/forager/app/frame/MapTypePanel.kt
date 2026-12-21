package com.zynergylabs.forager.app.frame

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/*
 * P6b: the map type panel the Layers row opens (Android's `ui/map/MapTypePanel.kt` and `ui/map/MapModeChips.kt` at pre-main
 * 970abaac5). A scrim (black at 0.32) fades in; a small panel of three chips, Trail · Topo · Street, fades and grows out of the
 * Layers row, its outer edge on the bar's outer edge and its middle on the row's (Android's anchor: the bar's side, the row's
 * offset). A chip tap applies that type and closes the panel: one tap. A tap on the scrim closes it with nothing changed.
 * Under reduced motion it only fades. The panel's fill is the icon bar's at the chrome's 80%, with the thin outline and no
 * shadow (RECORD -2154 there). Nothing is composed while it is closed and settled, so the map keeps every touch.
 */

/** Material 3's chip colours as Android's theme gives them (`ui/theme/Color.kt`, `Theme.kt`), by day and at night. */
private val CHIP_SELECTED_DAY = Color(0xFFF6DFC8) // secondaryContainer (MushroomContainerLight)
private val CHIP_SELECTED_LABEL_DAY = Color(0xFF3A2008) // onSecondaryContainer (MushroomOnContainerLight)
private val CHIP_SELECTED_NIGHT = Color(0xFFA2612C) // MushroomDeep, the night's rust red (RECORD -2069 there)
private val CHIP_SELECTED_LABEL_NIGHT = Color(0xFFF6DFC8) // onSecondaryContainer at night (RECORD -2093 there)
private val ON_SURFACE_DAY = Color(0xFF3B2E24) // Bark
private val ON_SURFACE_NIGHT = Color(0xFFEDE3D0) // Cream
/** `outlineVariant`: the grey chip's fill ("grey = chosen, but Trail is being shown instead") and an unselected chip's outline. */
internal val CHIP_ASIDE_DAY = Color(0xFFD5CEBF)
internal val CHIP_ASIDE_NIGHT = Color(0xFF444444)

private val CHIP_HEIGHT = 32.dp
private val CHIP_CORNER = 8.dp
private val PANEL_CORNER = 12.dp // Spacing.md
private val PANEL_PADDING = 8.dp // Spacing.sm
private val CHIP_GAP = 4.dp // Spacing.xs

/** One chip's tag, by type. */
internal fun mapTypeChipTag(type: MapType) = "frame.maptype.chip.${type.name}"

/**
 * The panel over the frame while [open]. [rowBounds] is the Layers row's bounds in the window (px); [onLeft] the bar's side.
 */
@Composable
internal fun MapTypePanel(
    open: Boolean,
    types: FrameMapTypes,
    colors: FrameColors,
    rowBounds: Rect,
    onLeft: Boolean,
    reduceMotion: Boolean,
    onChoose: (MapType) -> Unit,
    onDismiss: () -> Unit,
) {
    val motion = spring<Float>(dampingRatio = 0.9f, stiffness = 300f) // Material 3's slow spatial spring (panelMotionSpec)
    val growsFrom = if (onLeft) Alignment.CenterStart else Alignment.CenterEnd
    val enter: EnterTransition = fadeIn(motion) +
        if (reduceMotion) EnterTransition.None else expandIn(spring(dampingRatio = 0.9f, stiffness = 300f), expandFrom = growsFrom)
    val exit: ExitTransition = fadeOut(motion) +
        if (reduceMotion) ExitTransition.None else shrinkOut(spring(dampingRatio = 0.9f, stiffness = 300f), shrinkTowards = growsFrom)
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible = open, enter = fadeIn(motion), exit = fadeOut(motion), modifier = Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .testTag("frame.maptype.scrim")
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            )
        }
        AnimatedVisibility(
            visible = open,
            enter = enter,
            exit = exit,
            modifier = Modifier.offset { panelOffset(rowBounds, size, onLeft) },
        ) {
            val shape = RoundedCornerShape(PANEL_CORNER)
            Row(
                Modifier
                    .onSizeChanged { size = it }
                    .testTag("frame.maptype.panel")
                    .clip(shape)
                    .background(colors.chrome.copy(alpha = CHROME_OVER_MAP_ALPHA), shape)
                    .border(1.dp, colors.hairline, shape)
                    .keepsTouches()
                    .padding(horizontal = PANEL_PADDING),
                horizontalArrangement = Arrangement.spacedBy(CHIP_GAP),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MapType.entries.forEach { type ->
                    val selected = type == types.chosen
                    MapTypeChip(type, selected, selected && types.chosenStandsAside, colors.dark) {
                        onChoose(type)
                        onDismiss()
                    }
                }
            }
        }
    }
}

/** The panel placed beside the row: its outer edge on the row's outer edge, its middle on the row's middle. */
private fun panelOffset(row: Rect, size: IntSize, onLeft: Boolean): IntOffset {
    val x = if (onLeft) row.left else row.right - size.width
    return IntOffset(x.roundToInt(), (row.center.y - size.height / 2f).roundToInt())
}

/**
 * One chip (Material 3's FilterChip as Android draws it, `MapModeChips.kt:88-160`): 32 high with 8 corners, 16 on each side
 * of its label, in a 48-high touch row. Selected: the pale fill by day, the rust red at night, with a 1 outline in
 * `onSurface`; standing aside: the grey `outlineVariant` fill, the `onSurface` label, no outline; unselected: no fill, the
 * 1 `outlineVariant` outline and the `onSurfaceVariant` label.
 */
@Composable
private fun MapTypeChip(type: MapType, selected: Boolean, standsAside: Boolean, dark: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(CHIP_CORNER)
    val onSurface = if (dark) ON_SURFACE_NIGHT else ON_SURFACE_DAY
    val aside = if (dark) CHIP_ASIDE_NIGHT else CHIP_ASIDE_DAY
    val fill = when {
        standsAside -> aside
        selected -> if (dark) CHIP_SELECTED_NIGHT else CHIP_SELECTED_DAY
        else -> Color.Transparent
    }
    val label = when {
        standsAside -> onSurface
        selected -> if (dark) CHIP_SELECTED_LABEL_NIGHT else CHIP_SELECTED_LABEL_DAY
        else -> if (dark) Color(0xFFCFC9BE) else Color(0xFF5B5347) // onSurfaceVariant
    }
    val outline: Color? = when {
        standsAside -> null
        selected -> onSurface
        else -> aside
    }
    Box(
        Modifier
            .height(MIN_TOUCH)
            .clickable(role = Role.Button, onClick = onClick)
            // The chip's text is its label (Android's FilterChip: `label = { Text(mode.label) }`, no contentDescription,
            // MapModeChips.kt:113-120); a contentDescription as well made VoiceOver read the word twice ("Trail, Trail").
            .semantics { this.selected = selected }
            .testTag(mapTypeChipTag(type)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(CHIP_HEIGHT)
                .clip(shape)
                .background(fill, shape)
                .then(if (outline != null) Modifier.border(1.dp, outline, shape) else Modifier)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(type.chipLabel, style = TextStyle(color = label, fontSize = 14.sp, fontWeight = FontWeight.Medium))
        }
    }
}
