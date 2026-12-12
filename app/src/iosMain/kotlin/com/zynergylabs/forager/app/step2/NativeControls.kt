package com.zynergylabs.forager.app.step2

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import kotlinx.cinterop.useContents
import platform.Foundation.NSDate
import platform.Foundation.NSSelectorFromString
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UIDatePicker
import platform.UIKit.UIDatePickerMode
import platform.UIKit.UIDatePickerStyle
import platform.UIKit.UISegmentedControl
import platform.UIKit.UISwitch
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.accessibilityLabel
import platform.darwin.NSObject

/**
 * The iPhone's own controls in the panel and the sheet (the owner, RECORD -321 Q6 to Q8: "iPhone controls (Recommended)"):
 * a `UISwitch`, a `UISegmentedControl` and the `UIDatePicker`'s time wheels, through Compose's UIKit interop. VoiceOver
 * reads them as iOS does its own (a switch with its value, the selected segment, the wheels' values).
 *
 * **What is behind each (report 3.4).** Compose draws nothing where an interop view sits: the rectangle shows what is under
 * the Compose layer, the native map. So each control sits in a host view filled with [behind], what Compose would have drawn
 * there: the panel's chrome at 0.8, which over the map composites exactly as the panel's own fill does, or the sheet's
 * page colour. The host stays in Compose's order (not `placedAsOverlay`), so a sheet, its scrim and the message bar still
 * draw above it, as they do above the rest of the panel.
 */
/**
 * The native controls take part in VoiceOver (and the UI tests' accessibility tree) as iOS's own: Compose leaves an interop
 * view out of it unless asked (run 47800324262: no `Sundown alerts` switch found).
 */
@OptIn(ExperimentalComposeUiApi::class)
private val NATIVE_ACCESSIBILITY = UIKitInteropProperties(isNativeAccessibilityEnabled = true)

private class ValueChanged(private val onChange: () -> Unit) : NSObject() {
    @ObjCAction
    fun changed() = onChange()
}

private fun Color.toUIColor(): UIColor = UIColor.colorWithRed(red.toDouble(), green.toDouble(), blue.toDouble(), alpha.toDouble())

/** [control] filling a host view whose fill is set by [fillHost]. */
@OptIn(ExperimentalForeignApi::class)
private fun hostOf(control: UIView): UIView = UIView().also { host ->
    control.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
    host.addSubview(control)
}

/** The fill behind a control, kept to [behind] across theme changes. */
@Composable
private fun FillHost(host: UIView?, behind: Color) {
    SideEffect { host?.backgroundColor = behind.toUIColor() }
}

/** A switch's size after `sizeToFit`, at least its `intrinsicContentSize`, its frame left at that size at the origin. */
@OptIn(ExperimentalForeignApi::class)
private fun switchSize(control: UISwitch): Pair<Double, Double> {
    control.sizeToFit()
    val (fw, fh) = control.frame.useContents { size.width to size.height }
    val (iw, ih) = intrinsicSize(control)
    val w = maxOf(fw, iw)
    val h = maxOf(fh, ih)
    control.setFrame(platform.CoreGraphics.CGRectMake(0.0, 0.0, w, h))
    return control.frame.useContents { maxOf(w, size.width) to maxOf(h, size.height) }
}

/** A control's own size in points (`intrinsicContentSize`). */
@OptIn(ExperimentalForeignApi::class)
private fun intrinsicSize(view: UIView): Pair<Double, Double> = view.intrinsicContentSize.useContents { width to height }

/**
 * A `UISwitch` at its own size (51 by 31 pt before iOS 26; larger since, and a `UISwitch` keeps its size whatever frame it
 * is given, so a smaller host clipped it: report 3.4), [label] its VoiceOver label, on [behind].
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosSwitch(checked: Boolean, label: String, onChange: (Boolean) -> Unit, behind: Color, modifier: Modifier = Modifier, resync: Int = 0) {
    val control = remember { UISwitch().also { it.accessibilityLabel = label } }
    // The switch's own frame, not a host's: given a frame, a UISwitch on iOS 26.2 made itself 2 pt wider than asked (51 to
    // 53 pt, then 61 to 63 pt from `intrinsicContentSize`: runs 48235159856, 48241528595), so it is sized to fit and left
    // at that size, and its host is made that size.
    val (w, h) = remember { switchSize(control) }
    val host = remember { UIView().also { it.addSubview(control) } }
    val shown by rememberUpdatedState(checked)
    val change by rememberUpdatedState(onChange)
    val target = remember { ValueChanged { change(control.isOn()) } }
    // A write that failed (the review's S4): the switch moved by the person shows the stored value again.
    LaunchedEffect(resync) { if (control.isOn() != shown) control.setOn(shown, animated = true) }
    FillHost(host, behind)
    UIKitView(
        factory = {
            control.addTarget(target, NSSelectorFromString("changed"), UIControlEventValueChanged)
            control.setOn(checked, animated = false)
            host
        },
        modifier = modifier.size(w.dp, h.dp),
        update = { if (control.isOn() != checked) control.setOn(checked, animated = false) },
        properties = NATIVE_ACCESSIBILITY,
    )
}

/** A `UISegmentedControl` of [labels] at its own height, [selected] the index shown chosen, on [behind]. */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosSegmented(labels: List<String>, selected: Int, label: String, onSelect: (Int) -> Unit, behind: Color, modifier: Modifier = Modifier, resync: Int = 0) {
    val control = remember { UISegmentedControl(items = labels).also { it.accessibilityLabel = label } }
    val host = remember { hostOf(control) }
    val (_, h) = remember { intrinsicSize(control) }
    val shown by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelect)
    val target = remember { ValueChanged { select(control.selectedSegmentIndex.toInt()) } }
    // A write that failed (the review's S4): the segment the person chose gives way to the stored one.
    LaunchedEffect(resync) { if (control.selectedSegmentIndex.toInt() != shown) control.selectedSegmentIndex = shown.toLong() }
    FillHost(host, behind)
    UIKitView(
        factory = {
            control.addTarget(target, NSSelectorFromString("changed"), UIControlEventValueChanged)
            control.setFrame(host.bounds)
            host
        },
        modifier = modifier.height(h.dp),
        update = { if (control.selectedSegmentIndex.toInt() != selected) control.selectedSegmentIndex = selected.toLong() },
        properties = NATIVE_ACCESSIBILITY,
    )
}

/**
 * The time wheels (`UIDatePicker`, time only, wheels), starting at [initialEpochMillis], on [behind]; [onChange] with the
 * chosen time.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosTimeWheels(initialEpochMillis: Long, onChange: (epochMillis: Long) -> Unit, behind: Color, modifier: Modifier = Modifier) {
    val control = remember {
        UIDatePicker().also {
            it.datePickerMode = UIDatePickerMode.UIDatePickerModeTime
            it.preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleWheels
            it.date = NSDate.dateWithTimeIntervalSince1970(initialEpochMillis / 1_000.0)
        }
    }
    val host = remember { hostOf(control) }
    val change by rememberUpdatedState(onChange)
    val target = remember { ValueChanged { change((control.date.timeIntervalSince1970 * 1_000.0).toLong()) } }
    FillHost(host, behind)
    UIKitView(
        factory = {
            control.addTarget(target, NSSelectorFromString("changed"), UIControlEventValueChanged)
            control.setFrame(host.bounds)
            host
        },
        modifier = modifier.size(320.dp, 216.dp),
        properties = NATIVE_ACCESSIBILITY,
    )
}
