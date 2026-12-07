package com.zynergylabs.forager.app.record.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.domain.DistanceKind
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.MIN_TOUCH
import com.zynergylabs.forager.app.record.RecordScreenState
import com.zynergylabs.forager.app.record.RecordWords
import com.zynergylabs.forager.app.record.formatDistanceMiles

/**
 * The navigation display in the strip's card (proposal 4.2; RECORD -305 answer 8, "Line, dot, distance"): the distance home
 * along the walked route as the one large figure, with what it measures beside it (`DistanceKind.BY_TRAIL`, the shared
 * words), a status line, and the X. No arrow and no turn line: there is no compass in step 1, and the strip above already
 * says "Compass unavailable". The figure and the status each keep their own line, so a changing value moves nothing else.
 */
@Composable
fun NavigationCard(state: RecordScreenState, colors: FrameColors, onExit: () -> Unit) {
    val view = state.wayBack
    val figure = when {
        state.arrivedHeld -> RecordWords.ARRIVED
        view?.distanceHomeMeters != null -> "${formatDistanceMiles(view.distanceHomeMeters)} ${DistanceKind.BY_TRAIL.words}"
        else -> "—"
    }
    val status = when {
        state.arrivedHeld -> ""
        view == null -> RecordWords.LABEL_RETURN_WAITING
        view.isWithheld -> RecordWords.ROUTE_UNAVAILABLE
        else -> ""
    }
    Row(Modifier.fillMaxWidth().testTag(CARD_TAG), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            BasicText(
                figure,
                Modifier.testTag(DISTANCE_TAG),
                style = TextStyle(color = colors.onChrome, fontSize = 28.sp, fontWeight = FontWeight.SemiBold),
            )
            BasicText(status, Modifier.testTag(STATUS_TAG), style = TextStyle(color = colors.onChromeVariant, fontSize = 14.sp))
        }
        Box(
            Modifier
                .size(MIN_TOUCH)
                .clickable(role = Role.Button, onClick = onExit)
                .semantics { contentDescription = RecordWords.LABEL_STOP_NAVIGATING }
                .testTag(EXIT_TAG),
            contentAlignment = Alignment.Center,
        ) { XInCircle(colors.onChromeVariant) }
    }
}

const val CARD_TAG = "record.nav.card"
const val DISTANCE_TAG = "record.nav.distance"
const val STATUS_TAG = "record.nav.status"
const val EXIT_TAG = "record.nav.exit"
