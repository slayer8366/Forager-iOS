package com.zynergylabs.forager.app.offline

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.FrameColors
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UISlider
import platform.UIKit.accessibilityLabel
import platform.UIKit.UIView
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.darwin.NSObject
import kotlin.math.roundToInt

/** The slider's VoiceOver label, also the UI tests' handle on it (app.sliders["Radius"]). */
const val RADIUS_SLIDER_LABEL = "Radius"

private class SliderMoved(private val onMove: () -> Unit) : NSObject() {
    @OptIn(BetaInteropApi::class)
    @ObjCAction
    fun moved() = onMove()
}

private fun Color.toUIColor(): UIColor = UIColor.colorWithRed(red.toDouble(), green.toDouble(), blue.toDouble(), alpha.toDouble())

/**
 * The radius: iPhone's own `UISlider` in Forager's colours (the planner's Q2 under the owner's -245, "Forager look, iPhone
 * behaviour"), whole kilometres from `Region.MIN_RADIUS_KM` to `OfflineMapRepository.MAX_RADIUS_KM` (1 to 24, Android's
 * limits, `AvailabilityOfflineMapsUi.kt:226-232`); its thumb snaps to the whole kilometre it is moved to. VoiceOver reads it
 * as iOS's own slider (native accessibility, as the step 2 controls).
 */
@OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
@Composable
fun IosRadiusSlider(radiusKm: Int, colors: FrameColors, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val slider = remember {
        UISlider().also {
            it.minimumValue = Region.MIN_RADIUS_KM.toFloat()
            it.maximumValue = OfflineMapRepository.MAX_RADIUS_KM.toFloat()
            it.continuous = true
            it.accessibilityLabel = RADIUS_SLIDER_LABEL
            it.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        }
    }
    val change by rememberUpdatedState(onChange)
    val target = remember {
        SliderMoved {
            val whole = slider.value.roundToInt().coerceIn(Region.MIN_RADIUS_KM, OfflineMapRepository.MAX_RADIUS_KM)
            slider.setValue(whole.toFloat(), animated = false)
            change(whole)
        }
    }
    val host = remember { UIView().also { it.addSubview(slider) } }
    UIKitView(
        factory = {
            slider.addTarget(target, NSSelectorFromString("moved"), UIControlEventValueChanged)
            slider.setValue(radiusKm.toFloat(), animated = false)
            slider.setFrame(host.bounds)
            host
        },
        modifier = modifier,
        update = {
            slider.minimumTrackTintColor = colors.primary.toUIColor()
            slider.thumbTintColor = colors.primary.toUIColor()
            host.backgroundColor = colors.page.toUIColor()
            if (slider.value.roundToInt() != radiusKm) slider.setValue(radiusKm.toFloat(), animated = false)
        },
        properties = UIKitInteropProperties(isNativeAccessibilityEnabled = true),
    )
}
