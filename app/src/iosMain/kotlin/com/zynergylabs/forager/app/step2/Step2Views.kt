package com.zynergylabs.forager.app.step2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.alert.BACK_BY_ACTION_IM_BACK_TITLE
import com.zynergylabs.forager.app.alert.BACK_BY_ACTION_LATER_TITLE
import com.zynergylabs.forager.app.alert.backByTitle
import com.zynergylabs.forager.app.domain.BACK_BY_QUICK_HOURS
import com.zynergylabs.forager.app.domain.BackByChoice
import com.zynergylabs.forager.app.frame.CHROME_OVER_MAP_ALPHA
import com.zynergylabs.forager.app.frame.FrameColors
import com.zynergylabs.forager.app.frame.FrameQuickSettingsScope
import com.zynergylabs.forager.app.frame.FrameSheetScope
import com.zynergylabs.forager.app.frame.frameColors
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

/** The 44 pt hit region the proposal gives each of Back by's text buttons (3.4), Apple's minimum. */
private val TEXT_BUTTON_MIN = 44.dp

/**
 * The evening lines under the strip's position line (Android's `AvailabilityMapControlsUi.kt:491` to `:541`): the sundown
 * line, then Back by's, each only while recording, not while its return runs (the card has them then), and inside its window, fading in as the strip grows to hold it (the fade
 * alone under Reduce Motion).
 */
@Composable
fun EveningLines(model: Step2ScreenModel, clock: EveningClock) {
    val colors = frameColors()
    // Read so a time zone, locale or clock change writes the lines again (the review's S3).
    model.clockRevision.collectAsState().value
    val recording by model.recording.collectAsState()
    val shown by model.stripLinesShown.collectAsState()
    val sundown by model.sundown.collectAsState()
    val backBy by model.backBy.collectAsState()
    val sundownLine = sundown?.takeIf { shown && it.trackId == recording }?.let { sundownLineText(it.line, clock) }
    val backByLine = backBy?.takeIf { shown && it.trackId == recording }?.let { backByLineText(it, clock) }
    val style = TextStyle(color = colors.onChrome, fontSize = 14.sp)
    Column {
        EveningLine(sundownLine, style, "step2.line.sundown")
        EveningLine(backByLine, style, "step2.line.backBy")
    }
}

@Composable
internal fun EveningLine(text: String?, style: TextStyle, tag: String) {
    val reduceMotion = UIAccessibilityIsReduceMotionEnabled()
    // The words last shown, kept while the line fades out (Android's rememberLastShown).
    var last by remember { mutableStateOf(text) }
    if (text != null && text != last) last = text
    AnimatedVisibility(
        visible = text != null,
        enter = if (reduceMotion) fadeIn() else fadeIn() + expandVertically(expandFrom = Alignment.Top),
        exit = if (reduceMotion) fadeOut() else fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
    ) {
        BasicText(last ?: "", Modifier.padding(top = 2.dp).testTag(tag), style = style)
    }
}

/**
 * The quick-settings panel's content (Android's menu, `MapQuickSettings.kt:239` to `:290`, in the iPhone's controls, -321
 * Q6 to Q8): Back by, Sundown, Off-track reminder, then W6's standing line at the foot (Q10); no battery saver (Q12).
 */
@Composable
fun QuickSettingsContent(
    model: Step2ScreenModel,
    clock: EveningClock,
    panel: FrameQuickSettingsScope,
    onPickTime: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    val colors = frameColors()
    val body = TextStyle(color = colors.onChrome, fontSize = 15.sp)
    val title = body.copy(fontWeight = FontWeight.SemiBold)
    val small = TextStyle(color = colors.onChromeVariant, fontSize = 13.sp)
    val resync by model.controlsResync.collectAsState()
    Column(Modifier.width(296.dp).panelWayOut(panel), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BackBySection(model, clock, colors, title, body, small, onPickTime, onOpenNotificationSettings)
        Divider(colors)
        SwitchRow(SUNDOWN_ALERTS_LABEL, model.alertsEnabled.collectAsState().value, resync, body, "step2.qs.sundownAlerts", model::setAlertsEnabled)
        HiddenLabel(DARK_UNDER_TREES_LABEL, body)
        val margin by model.darknessMarginMinutes.collectAsState()
        IosSegmented(
            labels = DARKNESS_MARGIN_CHOICES.map { it.second },
            selected = DARKNESS_MARGIN_CHOICES.indexOfFirst { it.first == margin },
            label = DARK_UNDER_TREES_LABEL,
            resync = resync,
            onSelect = { i -> model.setDarknessMargin(DARKNESS_MARGIN_CHOICES[i].first) },
            behind = panelFill(),
            modifier = Modifier.fillMaxWidth().testTag("step2.qs.margin"),
        )
        Divider(colors)
        SwitchRow(OFF_TRACK_REMINDER_LABEL, model.offTrackReminder.collectAsState().value, resync, body, "step2.qs.offTrack", model::setOffTrackReminder)
        Divider(colors)
        BasicText(W6_STANDING_LINE, Modifier.testTag("step2.qs.w6"), style = small)
    }
}

@Composable
internal fun BackBySection(
    model: Step2ScreenModel,
    clock: EveningClock,
    colors: FrameColors,
    title: TextStyle,
    body: TextStyle,
    small: TextStyle,
    onPickTime: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
) {
    // Read so a time zone, locale or clock change writes "Back by 3:30 PM" again (the review's S3).
    model.clockRevision.collectAsState().value
    val recording by model.recording.collectAsState()
    val backBy by model.backBy.collectAsState()
    val notificationsOff by model.notificationsOff.collectAsState()
    if (recording == null) {
        BasicText(BACK_BY_TITLE, Modifier.semantics { heading() }, style = title)
        BasicText(BACK_BY_NOT_RECORDING_TEXT, Modifier.testTag("step2.qs.backBy.notRecording"), style = body)
        return
    }
    val set = backBy?.takeIf { it.trackId == recording }
    if (set == null) {
        BasicText(BACK_BY_TITLE, Modifier.semantics { heading() }, style = title)
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(backBySetText(set.backByAtEpochMillis, clock), Modifier.weight(1f).semantics { heading() }.testTag("step2.qs.backBy.set"), style = title)
            TextButton(BACK_BY_CLEAR_LABEL, colors, "step2.qs.backBy.clear") { model.clearBackBy() }
        }
        if (notificationsOff) {
            BasicText(N3_BACK_BY_NOTIFICATIONS_OFF, Modifier.testTag("step2.qs.n3"), style = small)
            TextButton(W1_SETTINGS, colors, "step2.qs.n3.settings", onOpenNotificationSettings)
        }
    }
    // Wraps onto further lines at the larger Dynamic Type sizes rather than squeezing the last buttons (the review's S5).
    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        BACK_BY_QUICK_HOURS.forEach { hours ->
            TextButton(backByQuickLabel(hours), colors, "step2.qs.backBy.${hours}h") { model.chooseBackBy(BackByChoice.HoursFromNow(hours)) }
        }
        TextButton(BACK_BY_PICK_LABEL, colors, "step2.qs.backBy.pick", onPickTime)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, resync: Int, style: TextStyle, tag: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = TEXT_BUTTON_MIN), verticalAlignment = Alignment.CenterVertically) {
        HiddenLabel(label, style, Modifier.weight(1f))
        IosSwitch(checked, label, onChange, behind = panelFill(), modifier = Modifier.testTag(tag), resync = resync)
    }
}

@Composable
private fun TextButton(text: String, colors: FrameColors, tag: String, onClick: () -> Unit) {
    Box(
        Modifier
            .defaultMinSize(minWidth = TEXT_BUTTON_MIN, minHeight = TEXT_BUTTON_MIN)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = TextStyle(color = colors.primary, fontSize = 15.sp, fontWeight = FontWeight.Medium))
    }
}

/** What the frame's panel draws behind its content: the chrome at the map chrome's 0.8 (`QuickSettingsPanel`). */
@Composable
private fun panelFill(): Color = frameColors().chrome.copy(alpha = CHROME_OVER_MAP_ALPHA)

/** A label VoiceOver does not read: the native control beside it carries the same words as its own label. */
@Composable
internal fun HiddenLabel(text: String, style: TextStyle, modifier: Modifier = Modifier) {
    BasicText(text, modifier.clearAndSetSemantics {}, style = style)
}

/** The panel's way out for VoiceOver: the escape gesture and a "Close" action, as the outside closer hides the strip. */
internal fun Modifier.panelWayOut(panel: FrameQuickSettingsScope): Modifier = semantics {
    dismiss(CLOSE_LABEL) { panel.close(); true }
    customActions = listOf(CustomAccessibilityAction(CLOSE_LABEL) { panel.close(); true })
}

@Composable
private fun Divider(colors: FrameColors) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline))
}

/**
 * "Pick a time…" (-321 Q8, "iPhone controls"): a fitted sheet titled "Back by" with the time wheels and **Set** / **Cancel**,
 * starting at the time set or an hour from now; Set sets Back by by the Pick-a-time rule (Android's answers, -332).
 */
@Composable
fun PickTimeSheet(model: Step2ScreenModel, sheet: FrameSheetScope) {
    val colors = frameColors()
    var chosen by remember { mutableLongStateOf(model.pickStartEpochMillis()) }
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(BACK_BY_TITLE, Modifier.semantics { heading() }, style = TextStyle(color = colors.onPage, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
        IosTimeWheels(chosen, onChange = { chosen = it }, behind = colors.page, modifier = Modifier.testTag("step2.pick.wheels"))
        Row {
            TextButton(CANCEL_LABEL, colors, "step2.pick.cancel") { sheet.dismiss() }
            Spacer(Modifier.width(24.dp))
            TextButton(SET_LABEL, colors, "step2.pick.set") {
                val (hour, minute) = localHourMinute(chosen)
                model.chooseBackBy(BackByChoice.AtTime(hour, minute))
                sheet.dismiss()
            }
        }
    }
}

/**
 * The sheet Back by's tap opens (-321 Q9, "Actions + tap opens sheet"): the alert's title for the tapped time and the same
 * two answers, which do what the notification's actions do and close it.
 */
@Composable
fun BackByAnswerSheet(trackId: String, atEpochMillis: Long, clock: EveningClock, answers: BackByAnswers, sheet: FrameSheetScope) {
    val colors = frameColors()
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(
            backByTitle(clock.full(atEpochMillis)),
            Modifier.semantics { heading() }.testTag("step2.answer.title"),
            style = TextStyle(color = colors.onPage, fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
        )
        Row {
            TextButton(BACK_BY_ACTION_IM_BACK_TITLE, colors, "step2.answer.imBack") { answers.imBack(trackId); sheet.dismiss() }
            Spacer(Modifier.width(24.dp))
            TextButton(BACK_BY_ACTION_LATER_TITLE, colors, "step2.answer.later") { answers.later(trackId); sheet.dismiss() }
        }
    }
}

/** What the answer sheet's buttons call: the notification's own answers ([com.zynergylabs.forager.app.alert.BackByResponses]). */
interface BackByAnswers {
    fun imBack(trackId: String)
    fun later(trackId: String)
}
