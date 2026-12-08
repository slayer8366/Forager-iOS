package com.zynergylabs.forager.app.step2

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.Foundation.NSDate
import platform.Foundation.NSSelectorFromString
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UIDatePicker
import platform.UIKit.UIDatePickerMode
import platform.UIKit.UIDatePickerStyle
import platform.UIKit.UISegmentedControl
import platform.UIKit.UISwitch
import platform.UIKit.accessibilityLabel
import platform.darwin.NSObject

/**
 * The iPhone's own controls in the panel and the sheet (the owner, RECORD -321 Q6 to Q8: "iPhone controls (Recommended)"):
 * a `UISwitch`, a `UISegmentedControl` and the `UIDatePicker`'s time wheels, through Compose's UIKit interop. VoiceOver
 * reads them as iOS does its own (a switch with its value, the selected segment, the wheels' values).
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

/** A `UISwitch` (51 by 31 pt), [label] its VoiceOver label. */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosSwitch(checked: Boolean, label: String, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, resync: Int = 0) {
    val box = remember { arrayOfNulls<UISwitch>(1) }
    val shown by rememberUpdatedState(checked)
    // A write that failed (the review's S4): the switch moved by the person shows the stored value again.
    LaunchedEffect(resync) { box[0]?.let { if (it.isOn() != shown) it.setOn(shown, animated = true) } }
    val target = remember { ValueChanged { box[0]?.let { onChange(it.isOn()) } } }
    UIKitView(
        factory = {
            UISwitch().also {
                box[0] = it
                it.accessibilityLabel = label
                it.addTarget(target, NSSelectorFromString("changed"), UIControlEventValueChanged)
            }
        },
        modifier = modifier.size(51.dp, 31.dp),
        update = { if (it.isOn() != checked) it.setOn(checked, animated = false) },
        properties = NATIVE_ACCESSIBILITY,
    )
}

/** A `UISegmentedControl` of [labels], [selected] the index shown chosen. */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosSegmented(labels: List<String>, selected: Int, label: String, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, resync: Int = 0) {
    val box = remember { arrayOfNulls<UISegmentedControl>(1) }
    val shown by rememberUpdatedState(selected)
    // A write that failed (the review's S4): the segment the person chose gives way to the stored one.
    LaunchedEffect(resync) { box[0]?.let { if (it.selectedSegmentIndex.toInt() != shown) it.selectedSegmentIndex = shown.toLong() } }
    val target = remember { ValueChanged { box[0]?.let { onSelect(it.selectedSegmentIndex.toInt()) } } }
    UIKitView(
        factory = {
            UISegmentedControl(items = labels).also {
                box[0] = it
                it.accessibilityLabel = label
                it.addTarget(target, NSSelectorFromString("changed"), UIControlEventValueChanged)
            }
        },
        modifier = modifier,
        update = { if (it.selectedSegmentIndex.toInt() != selected) it.selectedSegmentIndex = selected.toLong() },
        properties = NATIVE_ACCESSIBILITY,
    )
}

/** The time wheels (`UIDatePicker`, time only, wheels), starting at [initialEpochMillis]; [onChange] with the chosen hour and minute. */
@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosTimeWheels(initialEpochMillis: Long, onChange: (epochMillis: Long) -> Unit, modifier: Modifier = Modifier) {
    val box = remember { arrayOfNulls<UIDatePicker>(1) }
    val target = remember { ValueChanged { box[0]?.let { onChange((it.date.timeIntervalSince1970 * 1_000.0).toLong()) } } }
    UIKitView(
        factory = {
            UIDatePicker().also {
                box[0] = it
                it.datePickerMode = UIDatePickerMode.UIDatePickerModeTime
                it.preferredDatePickerStyle = UIDatePickerStyle.UIDatePickerStyleWheels
                it.date = NSDate.dateWithTimeIntervalSince1970(initialEpochMillis / 1_000.0)
                it.addTarget(target, NSSelectorFromString("changed"), UIControlEventValueChanged)
            }
        },
        modifier = modifier.size(320.dp, 216.dp),
        properties = NATIVE_ACCESSIBILITY,
    )
}
