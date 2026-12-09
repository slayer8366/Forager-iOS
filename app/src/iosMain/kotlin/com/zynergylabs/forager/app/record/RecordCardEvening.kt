package com.zynergylabs.forager.app.record

import androidx.compose.runtime.remember
import androidx.compose.ui.text.rememberTextMeasurer
import com.zynergylabs.forager.app.alert.IosAlerts
import com.zynergylabs.forager.app.alert.IosSundownPreferences
import com.zynergylabs.forager.app.domain.CurrentTimeProvider
import com.zynergylabs.forager.app.record.ui.CardEveningSlot
import com.zynergylabs.forager.app.step2.NavigationCardEvening
import com.zynergylabs.forager.app.step2.Step2ScreenModel
import com.zynergylabs.forager.app.step2.SystemEveningClock
import com.zynergylabs.forager.app.step2.cardEveningWidths
import com.zynergylabs.forager.app.step2.eveningBreaks
import kotlinx.coroutines.MainScope
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970

/**
 * The card's evening lines (RECORD -348): step 2's [NavigationCardEvening] over a read-only [Step2ScreenModel] of the same
 * alerts (its recording, sundown and Back by, as the strip's), and Android's break rule: the one line stays whole only where
 * it fits beside the card's left part and divider ([eveningBreaks] over [cardEveningWidths]; Android `NavigationInfo.kt:392-396`).
 * The model here is only read: nothing is written or refreshed through it; step 2's own model holds the panel.
 */
fun recordCardEvening(alerts: IosAlerts): CardEveningSlot {
    val model = Step2ScreenModel(
        alerts = alerts,
        preferences = IosSundownPreferences(),
        authorization = alerts.authorization,
        clock = CurrentTimeProvider { (NSDate().timeIntervalSince1970 * 1_000.0).toLong() },
        scope = MainScope(),
    )
    return { partsPx, dividerPx, leftNeedPx, style ->
        val measurer = rememberTextMeasurer()
        val breaks = remember(measurer, style, partsPx, dividerPx, leftNeedPx) {
            val widths = cardEveningWidths(SystemEveningClock) { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width }
            eveningBreaks(partsPx, dividerPx, leftNeedPx, widths)
        }
        NavigationCardEvening(model, SystemEveningClock, style, breaks)
    }
}
