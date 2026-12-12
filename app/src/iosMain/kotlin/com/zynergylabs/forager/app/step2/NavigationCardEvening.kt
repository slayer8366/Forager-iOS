package com.zynergylabs.forager.app.step2

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import com.zynergylabs.forager.app.domain.SundownLine
import com.zynergylabs.forager.app.domain.isShown

// The navigation card's evening lines, Android's (Forager pre-main 959cb67b3, `ui/availability/NavigationCardEvening.kt`;
// the owner's H5, Forager RECORD -2181), for J's `topCard` (RECORD -346, B). While the return runs the strip hides its lines
// and the card shows them here, stacked.

const val CARD_SUNSET_LABEL = "Sunset:"
const val CARD_DARK_LABEL = "Dark:"

/** The owner's separator, "▪︎" (U+25AA, U+FE0E), a space either side: where the one line breaks into two. */
const val CARD_EVENING_SEPARATOR = " ▪︎ "

/**
 * The card's sundown line: before sunset with no start-back time, "Sunset: 4:52 PM ▪︎ Dark: 5:23 PM" (no countdown), or
 * "Sunset: 4:52 PM" with no dusk; every other form the strip's words ([sundownLineText]).
 */
fun cardSundownLineText(line: SundownLine, clock: EveningClock): String? = when {
    !line.isShown() -> null
    line is SundownLine.BeforeSunset && line.startBackAtEpochMillis == null -> {
        val sunset = "$CARD_SUNSET_LABEL ${clock.full(line.sunsetAtEpochMillis)}"
        line.civilDuskAtEpochMillis?.let { "$sunset$CARD_EVENING_SEPARATOR$CARD_DARK_LABEL ${clock.full(it)}" } ?: sunset
    }
    else -> sundownLineText(line, clock)
}

/**
 * The lines broken into the pieces the card stacks, one per line: at " · ", the sundown line's first, then Back by's; with
 * [breakAtSquare] also at the "▪︎".
 */
fun eveningPieces(sundownLine: String?, backByLine: String?, breakAtSquare: Boolean = true): List<String> =
    listOfNotNull(sundownLine, backByLine)
        .flatMap { line -> line.split(" · ") }
        .flatMap { piece -> if (breakAtSquare) piece.split(CARD_EVENING_SEPARATOR.trim()) else listOf(piece) }
        .map(String::trim)
        .filter(String::isNotEmpty)

/** The widest clock time [clock] writes, one for each hour of a day, by [widthOf]. */
fun widestClockTime(clock: EveningClock, widthOf: (String) -> Int): String =
    (0 until 24).map { hour -> clock.full(hour * 3_600_000L + 58 * 60_000L) }.maxBy(widthOf)

/** The one-line form's width, and the wider of its two lines once broken, at their widest on [clock]. */
data class CardEveningWidths(val oneLinePx: Int, val brokenPx: Int)

fun cardEveningWidths(clock: EveningClock, widthOf: (String) -> Int): CardEveningWidths {
    val time = widestClockTime(clock, widthOf)
    val sunset = "$CARD_SUNSET_LABEL $time"
    val dark = "$CARD_DARK_LABEL $time"
    return CardEveningWidths(oneLinePx = widthOf("$sunset$CARD_EVENING_SEPARATOR$dark"), brokenPx = maxOf(widthOf(sunset), widthOf(dark)))
}

/** Whether the one line breaks at the "▪︎": it stays whole only where it fits beside the card's left part and divider. */
fun eveningBreaks(partsPx: Int, dividerPx: Int, leftNeedPx: Int, evening: CardEveningWidths): Boolean =
    leftNeedPx + dividerPx + evening.oneLinePx > partsPx

/** The next turn's reserve in that decision: a gap, its arrow, a gap and the widest turn distance (Android's). */
fun nextTurnReservePx(gapPx: Int, arrowPx: Int, turnDistancePx: Int): Int = gapPx + arrowPx + gapPx + turnDistancePx

/**
 * For J's `topCard`: the recording's evening lines as the card's stacked pieces, nothing when there are none.
 * [breakAtSquare] is J's, from its card's widths ([cardEveningWidths], [eveningBreaks]).
 */
@Composable
fun NavigationCardEvening(model: Step2ScreenModel, clock: EveningClock, style: TextStyle, breakAtSquare: Boolean, modifier: Modifier = Modifier) {
    val recording by model.recording.collectAsState()
    val sundown by model.sundown.collectAsState()
    val backBy by model.backBy.collectAsState()
    val sundownLine = sundown?.takeIf { it.trackId == recording }?.let { cardSundownLineText(it.line, clock) }
    val backByLine = backBy?.takeIf { it.trackId == recording }?.let { backByLineText(it, clock) }
    val pieces = eveningPieces(sundownLine, backByLine, breakAtSquare)
    if (pieces.isEmpty()) return
    Column(modifier.testTag("step2.card.evening")) {
        pieces.forEach { BasicText(it, style = style) }
    }
}
