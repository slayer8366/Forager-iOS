package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.util.fastAll
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlin.time.TimeSource

/** How far a swipe down must go to close the sheet: 80 dp, or a third of a sheet shorter than that allows. */
private val SHEET_CLOSE_DRAG = 80.dp

/** A flick that closes the sheet whatever its distance (the review's S3): lifted moving down at this speed, per second. */
private val SHEET_CLOSE_FLICK_PER_SECOND = 700.dp

/** A finger still this long before it lifts made no flick. */
private const val FLICK_STILL_MILLIS = 100L

/**
 * The sheet host (-245 "Android's, iPhone rules"): a scrim, then the sheet from the bottom with a grabber; a swipe down past
 * 80 dp (or a third of a shorter sheet), a downward flick, or a tap on the scrim closes it, and its caller is told once.
 * Content above the home indicator. The grabber takes no touch of its own (a touch on it starts the sheet's swipe, as on
 * iPhone's own sheets); VoiceOver closes the sheet through the grabber's or the scrim's "Close" action. Everything under
 * the sheet is hidden from VoiceOver while it is up (`MapFrame`).
 */
@Composable
internal fun BoxScope.FrameSheetView(
    state: MapScreenState,
    colors: FrameColors,
    safeBottom: Dp,
    safeLeft: Dp,
    safeRight: Dp,
    windowHeightPx: Float = 0f,
    safeTopPx: Float = 0f,
) {
    val sheet = state.sheet.shown ?: return
    key(sheet) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClickLabel = "Close") {
                    state.sheet.dismiss()
                }
                .semantics { contentDescription = "Close" }
                .testTag("frame.sheet.scrim"),
        )
        val closeMaxPx = with(LocalDensity.current) { SHEET_CLOSE_DRAG.toPx() }
        val flickPx = with(LocalDensity.current) { SHEET_CLOSE_FLICK_PER_SECOND.toPx() }
        var sheetHeightPx by remember { mutableFloatStateOf(0f) }
        val closePx = if (sheetHeightPx > 0f) minOf(closeMaxPx, sheetHeightPx / 3f) else closeMaxPx
        val currentClosePx by rememberUpdatedState(closePx)
        var dragPx by remember { mutableFloatStateOf(0f) }
        // Where the current touch came down, scrim or sheet: set by the scrim's reader at the down, read by the drag.
        val touch = remember { SheetTouch() }
        // Two heights (part 2's pre-build 1.4): as tall as the window under the safe top and 16 pt; resting at half or full.
        val twoHeights = sheet.heights == FrameSheetHeights.HALF_AND_FULL
        val tallPx = (windowHeightPx - safeTopPx - with(LocalDensity.current) { 16.dp.toPx() }).coerceAtLeast(0f)
        val halfGapPx = (tallPx - windowHeightPx / 2f).coerceAtLeast(0f)
        val restOffsetPx = if (twoHeights && state.sheet.rest == FrameSheetRest.HALF) halfGapPx else 0f
        val currentRestOffsetPx by rememberUpdatedState(restOffsetPx)
        val currentHalfGapPx by rememberUpdatedState(halfGapPx)
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                // Android's modal sheet: at most 640 wide, centred, over the whole window (the rail too, in landscape).
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                // The drag is read before the offset, in the host's coordinates, which the sheet's own move does not change.
                // The host's box is the sheet's full height from its top, before the offset moves the sheet down to its rest, so
                // above a sheet resting at half it covers the dimmed map (the Journal coder's finding). There it is the scrim:
                // a tap closes the sheet, as Android's Material sheet's scrim does (Android's RecordDetailsSheet.kt:38, "Back
                // and a scrim tap dismiss it"), and a drag there does not move the sheet. The sheet's drag is the sheet itself.
                .pointerInput(Unit) {
                    // Read in the Final pass and never consumed, so the sheet's own drag sees every event. Where the touch
                    // came down decides scrim or sheet, for this tap and for the drag below: Compose gives the drag's start
                    // where touch slop was crossed, not the down (DragGestureDetector.kt:549 to :565 in Compose 1.12.2), so a
                    // drag up from just below the sheet's edge was read as on the scrim (the review's S1). A touch that
                    // comes down above the drawn sheet and lifts unconsumed closes it.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                        val edge = currentRestOffsetPx + dragPx
                        touch.downOnScrim = down.position.y < edge
                        val log = state.readout.sheetTouchLog
                        log?.let { it.value = "down=${down.position.x.toInt()},${down.position.y.toInt()}:edge=${edge.toInt()}:onScrim=${touch.downOnScrim}" }
                        if (!touch.downOnScrim) return@awaitEachGesture
                        // Not Compose's waitForUpOrCancellation(Final): after any event that is not the up it awaits the NEXT
                        // event's Final pass as its consume check (TapGestureDetector.kt in Compose 1.12.2, the second
                        // awaitPointerEvent in waitForUpOrCancellation), so when one event comes between the down and the up the
                        // up is taken as that check and the wait never ends: the landscape tap at (437, 30) (app 48451898081,
                        // sheetTouch showed the down and nothing after). Every event is read here, once.
                        var closed = false
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val c = event.changes.first()
                            log?.let { it.value += ":${event.type}/p=${c.pressed}/c=${c.isConsumed}/${c.position.x.toInt()},${c.position.y.toInt()}/t=${c.uptimeMillis - down.uptimeMillis}" }
                            if (event.changes.fastAll { !it.pressed }) {
                                closed = event.changes.fastAll { !it.isConsumed }
                                break
                            }
                            if (event.changes.fastAny { it.isConsumed || it.position.x < 0f || it.position.y < 0f || it.position.x > size.width || it.position.y > size.height }) break
                        }
                        log?.let { it.value += if (closed) ":closed" else ":not-closed" }
                        if (closed) state.sheet.dismiss()
                    }
                }
                .pointerInput(Unit) {
                    val tracker = VelocityTracker()
                    // Whether this drag began above the drawn sheet, on the scrim: then it moves nothing.
                    var onScrim = false
                    // When the finger last moved: a finger that stops before it lifts has no flick, whatever the moves before.
                    var lastMove = TimeSource.Monotonic.markNow()
                    var dragStart = TimeSource.Monotonic.markNow()
                    detectVerticalDragGestures(
                        onDragStart = {
                            onScrim = touch.downOnScrim
                            tracker.resetTracking()
                            dragStart = TimeSource.Monotonic.markNow()
                            lastMove = dragStart
                        },
                        onDragEnd = {
                            if (onScrim) {
                                onScrim = false
                                return@detectVerticalDragGestures
                            }
                            val stillFor = lastMove.elapsedNow().inWholeMilliseconds
                            // The tracker's last speed, or the drag's own average for a flick too short for the tracker's samples
                            // (run 47656489657: a fast 20 pt flick read as none); the larger of the two, up or down.
                            val seconds = (dragStart.elapsedNow().inWholeMilliseconds - stillFor).coerceAtLeast(1L) / 1000f
                            val tracked = tracker.calculateVelocity().y
                            val average = dragPx / seconds
                            val downPerSecond = when {
                                stillFor > FLICK_STILL_MILLIS -> 0f
                                kotlin.math.abs(average) > kotlin.math.abs(tracked) -> average
                                else -> tracked
                            }
                            if (twoHeights) {
                                val next = sheetRestAfterDrag(state.sheet.rest, dragPx, downPerSecond, currentHalfGapPx, closeMaxPx, flickPx)
                                if (next == null) state.sheet.dismiss() else state.sheet.restAt(next)
                                dragPx = 0f
                            } else if (dragPx > 0f && (dragPx > currentClosePx || downPerSecond >= flickPx)) {
                                state.sheet.dismiss()
                            } else {
                                dragPx = 0f
                            }
                        },
                        onDragCancel = { dragPx = 0f },
                    ) { change, amount ->
                        if (onScrim) return@detectVerticalDragGestures
                        tracker.addPosition(change.uptimeMillis, change.position)
                        lastMove = TimeSource.Monotonic.markNow()
                        change.consume()
                        dragPx = (dragPx + amount).coerceAtLeast(if (twoHeights) -currentRestOffsetPx else 0f)
                    }
                }
                .then(if (twoHeights) Modifier.height(with(LocalDensity.current) { tallPx.toDp() }) else Modifier)
                .offset { IntOffset(0, (currentRestOffsetPx + dragPx).roundToInt()) }
                .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                .onGloballyPositioned { state.readout.sheetTopPx = it.boundsInRoot().top }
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
                            // The review's S5: VoiceOver and Switch Control reach a two-height sheet's rests here.
                            if (twoHeights) {
                                customActions = listOf(
                                    CustomAccessibilityAction("Expand") { state.sheet.expand(); true },
                                    CustomAccessibilityAction("Collapse") { state.sheet.collapse(); true },
                                )
                            }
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

/** Where the sheet host's current touch came down (the review's S1). */
private class SheetTouch {
    var downOnScrim = false
}
