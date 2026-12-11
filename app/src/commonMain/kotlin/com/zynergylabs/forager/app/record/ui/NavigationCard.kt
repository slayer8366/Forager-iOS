package com.zynergylabs.forager.app.record.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.domain.DistanceKind
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.record.RecordScreenState
import com.zynergylabs.forager.app.record.RecordWords
import com.zynergylabs.forager.app.record.formatDistanceMiles

/**
 * The card's evening lines (RECORD -348; step 2's `NavigationCardEvening`): given the card's parts width, the divider's
 * width and the left part's widest need, it decides itself whether the one line breaks at the "▪︎" (Android's
 * `eveningBreaks`), and draws the stacked pieces in [style], or nothing.
 */
typealias CardEveningSlot = @Composable (partsPx: Int, dividerPx: Int, leftNeedPx: Int, style: TextStyle) -> Unit

/**
 * The navigation display in the strip's card (proposal 4.2; RECORD -305 answer 8, "Line, dot, distance"), laid out as
 * Android's card today (Forager pre-main c38f2f5e2: `ui/availability/NavigationCardParts.kt`, `NavigationCardRightPart.kt`,
 * `NavigationInfo.kt:356-420`): the left part, the distance home as the one large figure with what it measures beside it
 * (`DistanceKind.BY_TRAIL`); a divider running the card's height; the right part, centred: the evening lines
 * ([evening], `RightPart`'s `EveningStack`) and under them the status words (`StatusSpace`; the owner's H2, "Under the
 * evening line"); then the X. No arrow and no turn line: there is no compass in step 1, and the strip already says "Compass
 * unavailable".
 */
@Composable
fun NavigationCard(state: RecordScreenState, colors: FrameColors, evening: CardEveningSlot? = null, onExit: () -> Unit) {
    val view = state.wayBack
    // The owner's S4 ruling (2026-12-10): the track never read, three reads in a row failed: Android's "Unable to calculate
    // route" in place of the dash, and no waiting words under it. A read that works clears it.
    val notRead = !state.arrivedHeld && view == null && state.trackNotRead
    val figure = when {
        state.arrivedHeld -> RecordWords.ARRIVED
        view?.distanceHomeMeters != null -> "${formatDistanceMiles(view.distanceHomeMeters)} ${DistanceKind.BY_TRAIL.words}"
        notRead -> RecordWords.ROUTE_UNAVAILABLE
        else -> "—"
    }
    val status = when {
        state.arrivedHeld || notRead -> ""
        view == null -> RecordWords.LABEL_RETURN_WAITING
        view.isWithheld -> RecordWords.ROUTE_UNAVAILABLE
        else -> ""
    }
    val figureStyle = TextStyle(color = colors.onChrome, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
    // The words in the figure's place are a sentence, not a figure: the status words' size, on up to two lines.
    val shownStyle = if (notRead) figureStyle.copy(fontSize = 16.sp) else figureStyle
    val figureLines = if (notRead) 2 else 1
    // Android's `labelMedium` with tabular figures for the evening lines, and `labelMedium` for the status words.
    val eveningStyle = TextStyle(color = colors.onChrome, fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    val statusStyle = TextStyle(color = colors.onChromeVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // The left part's widest need, decided once for the card's style, as Android's `rememberCardEvening`.
    val leftNeedPx = remember(measurer, figureStyle) {
        WIDEST_FIGURES.maxOf { measurer.measure(it, figureStyle, maxLines = 1, softWrap = false).size.width }
    }
    // The right part's narrowest useful width: the widest evening piece once broken (Android's `brokenPx`).
    val rightNeedPx = remember(measurer, eveningStyle) {
        WIDEST_EVENING_PIECES.maxOf { measurer.measure(it, eveningStyle, maxLines = 1, softWrap = false).size.width }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().testTag(CARD_TAG)) {
        val dividerPx = with(density) { (DIVIDER_GAP * 2 + DIVIDER_WIDTH).roundToPx() }
        val partsPx = constraints.maxWidth - with(density) { MIN_TOUCH.roundToPx() }
        val exit: @Composable () -> Unit = {
            Box(
                Modifier
                    .size(MIN_TOUCH)
                    .clickable(role = Role.Button, onClick = onExit)
                    .semantics { contentDescription = RecordWords.LABEL_STOP_NAVIGATING }
                    .testTag(EXIT_TAG),
                contentAlignment = Alignment.Center,
            ) { XInCircle(colors.onChromeVariant, colors.chrome) }
        }
        val right: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                evening?.invoke(partsPx, dividerPx, leftNeedPx, eveningStyle)
                if (status.isNotEmpty()) BasicText(status, Modifier.fillMaxWidth().testTag(STATUS_TAG), style = statusStyle)
            }
        }
        if (partsPx >= leftNeedPx + dividerPx + rightNeedPx) {
            // Side by side, as Android's card: the left part at its widest need, the divider, the right part, the X.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(with(density) { leftNeedPx.toDp() })) {
                    BasicText(figure, Modifier.testTag(DISTANCE_TAG), style = shownStyle, maxLines = figureLines)
                }
                Box(Modifier.padding(horizontal = DIVIDER_GAP).width(DIVIDER_WIDTH).fillMaxHeight().background(colors.hairline))
                right(Modifier.weight(1f))
                exit()
            }
        } else {
            // Too narrow for both beside each other (the landscape card, capped at the foot of the strip's column): the
            // figure and the X on one line, the evening lines and the status under a line, whole, rather than a right part a
            // few letters wide (run 48509184545's landscape screenshot).
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { BasicText(figure, Modifier.testTag(DISTANCE_TAG), style = shownStyle, maxLines = figureLines) }
                    exit()
                }
                Box(Modifier.padding(vertical = 4.dp).fillMaxWidth().height(DIVIDER_WIDTH).background(colors.hairline))
                right(Modifier.fillMaxWidth())
            }
        }
    }
}

/** The figures at their widest, for the left part's width (Android's `longestCardFigurePx`, in miles and feet). */
private val WIDEST_EVENING_PIECES = listOf("Sunset: 12:58 PM", "Back by 12:58 PM", "Dark since 12:58 PM")

private val WIDEST_FIGURES = listOf("1319 ft ${DistanceKind.BY_TRAIL.words}", "88.8 mi ${DistanceKind.BY_TRAIL.words}", RecordWords.ARRIVED)

private val DIVIDER_GAP = 8.dp
private val DIVIDER_WIDTH = 1.dp

const val CARD_TAG = "record.nav.card"
const val DISTANCE_TAG = "record.nav.distance"
const val STATUS_TAG = "record.nav.status"
const val EXIT_TAG = "record.nav.exit"
