package com.zynergylabs.forager.app.night

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.frame.keepsTouches
import kotlinx.coroutines.launch

/**
 * One page pushed on the Tools tab (step 5, piece B; lifted unchanged in behaviour from the Settings page's container): the
 * back button at the top left, labelled with the page it returns to ([backTitleOf]) and hinted "Back", or a swipe that starts
 * at the left edge (iPhone's own back gesture): past a third of the width, or flicked, it goes back; short of that it springs
 * back. Only the page on top ([onTop]) takes the swipe and is in VoiceOver's reach; a page under it is out of reach, as on
 * iPhone. [content] fills the rest of the page under the back button.
 */
@Composable
internal fun PushedPage(
    page: ToolsPageId,
    onTop: Boolean,
    offsetPx: Animatable<Float, AnimationVector1D>,
    widthPx: Float,
    onBack: () -> Unit,
    reduceMotion: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = frameColors()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.safeDrawing
    val safeTop = with(density) { insets.getTop(density).toDp() }
    val safeLeft = with(density) { insets.getLeft(density, direction).toDp() }
    val safeRight = with(density) { insets.getRight(density, direction).toDp() }
    val scope = rememberCoroutineScope()
    val edgePx = with(density) { EDGE_SWIPE_ZONE.toPx() }
    val flickPx = with(density) { FLICK_SPEED.toPx() }
    val backTitle = backTitleOf(page)
    // The back swipe is read on this outer box, which does not move: the finger is measured against the screen, not against
    // the page it is moving (run 48227368824, attempt 1: inside the moving page the measure fed back on itself, the page
    // jumped about under the finger and a long swipe could spring back; post-build section 21).
    Box(
        Modifier
            .fillMaxSize()
            .then(
                if (!onTop) Modifier else Modifier.pointerInput(widthPx) {
                    // iPhone's back swipe: only a touch that starts within the edge zone at the left; everything else is the page's.
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.position.x > edgePx) return@awaitEachGesture
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, down.position)
                        var dx = 0f
                        var dragging = false
                        var cancelled = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            tracker.addPosition(change.uptimeMillis, change.position)
                            dx = change.position.x - down.position.x
                            if (!change.pressed) {
                                // The review's S5: a touch the system cancelled is not a release. Compose hands a cancel over
                                // as a lift that is consumed already (SuspendingPointerInputFilter.onCancelPointerInput); a
                                // finger's lift here is not (nothing under the edge zone consumes it).
                                cancelled = change.isConsumed
                                break
                            }
                            if (dragging || dx > viewConfiguration.touchSlop) {
                                dragging = true
                                change.consume()
                                scope.launch { offsetPx.snapTo(dx.coerceIn(0f, widthPx)) }
                            }
                        }
                        if (!dragging) return@awaitEachGesture
                        val speed = tracker.calculateVelocity().x
                        if (backSwipeEndGoesBack(cancelled, dx, speed, widthPx, flickPx)) {
                            onBack()
                        } else if (reduceMotion) {
                            scope.launch { offsetPx.snapTo(0f) }
                        } else {
                            scope.launch { offsetPx.animateTo(0f, spring(dampingRatio = 1f, stiffness = PUSH_STIFFNESS)) }
                        }
                    }
                },
            ),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationX = offsetPx.value }
                .background(colors.page)
                .keepsTouches()
                .then(if (onTop) Modifier.semantics { isTraversalGroup = true } else Modifier.clearAndSetSemantics { })
                .testTag(page.tag),
        ) {
            Column(Modifier.padding(top = safeTop, start = safeLeft, end = safeRight)) {
                Row(
                    Modifier
                        .padding(start = 4.dp)
                        .heightIn(min = MIN_TOUCH)
                        .widthIn(min = MIN_TOUCH)
                        .clickable(role = Role.Button, onClickLabel = "Back") { onBack() }
                        .semantics { contentDescription = backTitle }
                        .testTag(page.backTag)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RowGlyph(RowGlyphKind.BACK, colors.primary)
                    // The words are drawn only: the button's label is its description, once (Compose on iOS reads a merged
                    // node's descriptions and texts together; app 51888321610 heard "Tools, Tools").
                    BasicText(backTitle, Modifier.padding(start = 2.dp).clearAndSetSemantics { }, style = TextStyle(color = colors.primary, fontSize = 17.sp))
                }
                content()
            }
        }
    }
}
