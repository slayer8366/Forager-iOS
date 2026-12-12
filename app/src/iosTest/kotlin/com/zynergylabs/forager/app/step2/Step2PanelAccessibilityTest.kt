package com.zynergylabs.forager.app.step2

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zynergylabs.forager.app.domain.BACK_BY_QUICK_HOURS
import com.zynergylabs.forager.app.frame.FrameQuickSettingsScope
import com.zynergylabs.forager.app.frame.frameColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel

/**
 * The review's S5, by the semantics VoiceOver reads and the bounds a large Dynamic Type size gives: a switch's or the
 * segmented control's words read once (the native control's), Back by's row wrapping inside the 296 pt panel, an evening
 * line wrapping in the strip, and the panel's way out.
 */
@OptIn(ExperimentalTestApi::class)
class Step2PanelAccessibilityTest {

    /** About the largest accessibility size (AX5 is about 3.1 times the default body). */
    private val largest = 3.2f

    @Test
    fun aHiddenLabelIsNotReadBesideItsControl() = runComposeUiTest {
        setContent { HiddenLabel(SUNDOWN_ALERTS_LABEL, TextStyle()) }
        onAllNodesWithText(SUNDOWN_ALERTS_LABEL).assertCountEquals(0)
    }

    @Test
    fun backBysRowWrapsInsideThePanelAtTheLargestSize() = runComposeUiTest {
        val scope = MainScope()
        val rig = Step2Rig(scope)
        rig.record()
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, largest)) {
                Box(Modifier.width(296.dp)) {
                    val colors = frameColors()
                    val style = TextStyle(fontSize = 15.sp)
                    BackBySection(rig.model, SystemEveningClock, colors, style, style, style, {}, {})
                }
            }
        }
        waitForIdle()
        val tags = BACK_BY_QUICK_HOURS.map { "step2.qs.backBy.${it}h" } + "step2.qs.backBy.pick"
        val bounds = tags.map { onNodeWithTag(it).getBoundsInRoot() }
        tags.zip(bounds).forEach { (tag, b) ->
            println("STEP2SCREEN at ${largest}x: $tag ${b.left} to ${b.right}, top ${b.top}")
            assertTrue(b.right <= 296.dp + 0.5.dp, "$tag ends at ${b.right}, past the panel's 296")
            assertTrue(b.right - b.left >= 44.dp, "$tag squeezed to ${b.right - b.left}")
        }
        assertTrue(bounds.last().top > bounds.first().top, "Back by's row did not wrap at ${largest}x")
        scope.cancel()
    }

    @Test
    fun anEveningLineWrapsInTheStripAtTheLargestSize() = runComposeUiTest {
        val text = "Sunset 6:42 PM · start back by 5:32"
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, largest)) {
                Box(Modifier.width(200.dp)) { EveningLine(text, TextStyle(fontSize = 14.sp), "line") }
                Box(Modifier.width(2_000.dp)) { EveningLine("Sunset", TextStyle(fontSize = 14.sp), "one") }
            }
        }
        waitForIdle()
        val line = onNodeWithTag("line").getBoundsInRoot()
        val one = onNodeWithTag("one").getBoundsInRoot()
        assertTrue(line.right - line.left <= 200.dp + 0.5.dp, "the line ran past the strip")
        assertTrue(line.bottom - line.top > (one.bottom - one.top) * 1.5f, "the line did not wrap")
    }

    @Test
    fun thePanelHasAWayOutForVoiceOver() = runComposeUiTest {
        var closed = 0
        val panel = object : FrameQuickSettingsScope { override fun close() { closed++ } }
        setContent { Box(Modifier.size(100.dp).panelWayOut(panel).testTag("panel")) }
        onNodeWithTag("panel").performSemanticsAction(SemanticsActions.Dismiss)
        assertEquals(1, closed, "the escape gesture did not close the panel")
        val custom = onNodeWithTag("panel").fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.CustomActions)
        val close = custom?.singleOrNull { it.label == CLOSE_LABEL }
        assertTrue(close != null, "no Close action")
        close.action()
        assertEquals(2, closed, "the Close action did not close the panel")
    }
}
