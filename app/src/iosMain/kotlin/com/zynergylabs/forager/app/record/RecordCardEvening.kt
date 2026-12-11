package com.zynergylabs.forager.app.record

import androidx.compose.runtime.remember
import androidx.compose.ui.text.rememberTextMeasurer
import com.zynergylabs.forager.app.record.ui.CardEveningSlot
import com.zynergylabs.forager.app.step2.NavigationCardEvening
import com.zynergylabs.forager.app.step2.SystemEveningClock
import com.zynergylabs.forager.app.step2.cardEveningWidths
import com.zynergylabs.forager.app.step2.eveningBreaks
import com.zynergylabs.forager.app.step2.step2ScreenModel

/**
 * The card's evening lines (RECORD -348): step 2's [NavigationCardEvening] over step 2's own model ([step2ScreenModel], the
 * one the strip's lines come from), and Android's break rule: the one line stays whole only where it fits beside the card's
 * left part and divider ([eveningBreaks] over [cardEveningWidths]; Android `NavigationInfo.kt:392-396`). Nothing is drawn
 * where step 2's screen is not installed (the frame's own test slots).
 */
fun recordCardEvening(): CardEveningSlot = { partsPx, dividerPx, leftNeedPx, style ->
    val model = step2ScreenModel()
    if (model != null) {
        val measurer = rememberTextMeasurer()
        val breaks = remember(measurer, style, partsPx, dividerPx, leftNeedPx) {
            val widths = cardEveningWidths(SystemEveningClock) { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
            eveningBreaks(partsPx, dividerPx, leftNeedPx, widths)
        }
        NavigationCardEvening(model, SystemEveningClock, style, breaks)
    }
}
