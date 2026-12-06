package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** How far a swipe down must go to close the sheet: 80 dp, or a third of a sheet shorter than that allows. */
private val SHEET_CLOSE_DRAG = 80.dp

/**
 * The sheet host (-245 "Android's, iPhone rules"): a scrim, then the sheet from the bottom with a grabber; a swipe down past
 * 80 dp or a tap on the scrim closes it, and its caller is told once. Content above the home indicator. The grabber takes
 * no touch of its own (a touch on it is the start of the swipe, as on iPhone's own sheets); VoiceOver closes the sheet
 * through its action.
 */
@Composable
internal fun BoxScope.FrameSheetView(state: MapScreenState, colors: FrameColors, safeBottom: Dp, safeLeft: Dp, safeRight: Dp) {
    val sheet = state.sheet.shown ?: return
    key(sheet) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { state.sheet.dismiss() }
                .testTag("frame.sheet.scrim"),
        )
        val closeMaxPx = with(LocalDensity.current) { SHEET_CLOSE_DRAG.toPx() }
        var sheetHeightPx by remember { mutableFloatStateOf(0f) }
        val closePx = if (sheetHeightPx > 0f) minOf(closeMaxPx, sheetHeightPx / 3f) else closeMaxPx
        val currentClosePx by rememberUpdatedState(closePx)
        var dragPx by remember { mutableFloatStateOf(0f) }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                // The drag is read before the offset, in the host's coordinates, which the sheet's own move does not change.
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (dragPx > currentClosePx) state.sheet.dismiss() else dragPx = 0f },
                        onDragCancel = { dragPx = 0f },
                    ) { change, amount ->
                        change.consume()
                        dragPx = (dragPx + amount).coerceAtLeast(0f)
                    }
                }
                .offset { IntOffset(0, dragPx.roundToInt()) }
                .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                .semantics { isTraversalGroup = true }
                .testTag("frame.sheet")
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(colors.page),
        ) {
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 48.dp, height = 24.dp)
                        .semantics {
                            contentDescription = "Close"
                            role = Role.Button
                            onClick { state.sheet.dismiss(); true }
                        }
                        .testTag("frame.sheet.grabber"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(width = 36.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(colors.onPage.copy(alpha = 0.4f)))
                }
                Column(
                    Modifier
                        .padding(bottom = safeBottom + 16.dp, start = safeLeft + 16.dp, end = safeRight + 16.dp)
                        .semantics { isTraversalGroup = true }
                        .testTag("frame.sheet.content")
                        .fillMaxWidth(),
                ) { sheet.content(state.sheet) }
            }
        }
    }
}
