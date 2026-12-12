package com.zynergylabs.forager.app.record.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.record.RecordScreenState

/**
 * Record above Return, in the cluster's pill slot (RECORD -305 answer 1, "In the cluster"; proposal 2.3's table), as
 * Android's `TrailheadControls`: icons only, each button a full 48 by 48 touch square, Record a round badge whose shape does
 * not change under the finger (a red dot; filled red with a stop square while recording), Return a directions mark, dimmed
 * and taking no tap before a recording, an X in a circle while returning, in the primary colour or, off track, red.
 * [horizontal] lays them side by side (the landscape L): Record outer, under the bar's column, Return inboard, as Android's
 * `landscapePill` does; [onLeftSide] is the cluster's side, so outer is the left on the left and the right on the right.
 */
@Composable
fun RecordPill(
    state: RecordScreenState,
    colors: FrameColors,
    horizontal: Boolean,
    onLeftSide: Boolean = false,
    onRecord: () -> Unit,
    onReturn: () -> Unit,
) {
    val record: @Composable () -> Unit = { RecordButton(state, colors, onRecord) }
    val back: @Composable () -> Unit = { ReturnButton(state, colors, onReturn) }
    if (horizontal) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { if (onLeftSide) { record(); back() } else { back(); record() } }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { record(); back() }
    }
}

@Composable
private fun RecordButton(state: RecordScreenState, colors: FrameColors, onClick: () -> Unit) {
    val recording = state.isRecording
    Box(
        Modifier
            .size(MIN_TOUCH)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = state.recordLabel }
            .testTag(RECORD_TAG),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .background(if (recording) recordFill(colors.dark) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(24.dp)) {
                val u = size.minDimension / 24f
                if (recording) {
                    drawRect(recordOnFill(colors.dark), topLeft = Offset(7f * u, 7f * u), size = Size(10f * u, 10f * u))
                } else {
                    drawCircle(signalRed(colors.dark), radius = 7f * u)
                }
            }
        }
    }
}

@Composable
private fun ReturnButton(state: RecordScreenState, colors: FrameColors, onClick: () -> Unit) {
    val enabled = state.returnEnabled
    val tint = when {
        state.returning && state.offTrack -> signalRed(colors.dark)
        state.returning -> colors.primary
        enabled -> colors.onChrome
        else -> colors.onChrome.copy(alpha = DISABLED_ALPHA)
    }
    Box(
        Modifier
            .size(MIN_TOUCH)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = state.returnLabel }
            .testTag(RETURN_TAG),
        contentAlignment = Alignment.Center,
    ) {
        if (state.returning) XInCircle(tint, colors.chrome) else DirectionsMark(tint, colors.chrome)
    }
}

/**
 * An X in a filled circle (Android's `Icons.Filled.Cancel`), the X cut out in [mark], the chrome's own colour, as Android's
 * filled icon shows the background through it (run 48509184545's dark screenshots: a white mark on a light tint vanished).
 */
@Composable
internal fun XInCircle(tint: Color, mark: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.minDimension / 24f
        drawCircle(tint, radius = 10f * u)
        val stroke = Stroke(width = 2.2f * u, cap = StrokeCap.Round)
        val x = Path().apply { moveTo(8.5f * u, 8.5f * u); lineTo(15.5f * u, 15.5f * u); moveTo(15.5f * u, 8.5f * u); lineTo(8.5f * u, 15.5f * u) }
        drawPath(x, mark, style = stroke)
    }
}

/** A turn arrow in a diamond (after Android's `Icons.Filled.Directions`), the arrow in [mark], as [XInCircle]'s X. */
@Composable
private fun DirectionsMark(tint: Color, mark: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.minDimension / 24f
        val diamond = Path().apply { moveTo(12f * u, 2f * u); lineTo(22f * u, 12f * u); lineTo(12f * u, 22f * u); lineTo(2f * u, 12f * u); close() }
        drawPath(diamond, tint)
        val stroke = Stroke(width = 2f * u, cap = StrokeCap.Round)
        val arrow = Path().apply {
            moveTo(9f * u, 16f * u); lineTo(9f * u, 11.5f * u); lineTo(14.5f * u, 11.5f * u)
            moveTo(12.5f * u, 9f * u); lineTo(15f * u, 11.5f * u); lineTo(12.5f * u, 14f * u)
        }
        drawPath(arrow, mark, style = stroke)
    }
}

const val RECORD_TAG = "record.record"
const val RETURN_TAG = "record.return"
