package com.zynergylabs.forager.app.night

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.zynergylabs.forager.app.frame.LocalFrameDark
import com.zynergylabs.forager.app.frame.frameColors
import com.zynergylabs.forager.app.frame.frameColorsFor
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The fade, ported from Android's `NightModeFadeTest` (pre-build section 6, test 3), through [NightModeBlend] and the frame's
 * own colours (`frameColors()` reading [LocalFrameDark]). What a screen is composed with shows whether the change recomposes
 * once or every frame; what is drawn (the root captured frame by frame) shows the blend: never outside the two ends, several
 * frames between them, over within 30 frames. Reduced motion: dark from the first frame. How it looks on an iPhone is a
 * device item.
 */
@OptIn(ExperimentalTestApi::class)
class NightModeBlendTest {
    private val light = frameColorsFor(false).page
    private val darkEnd = frameColorsFor(true).page
    private val dark = mutableStateOf(false)

    /** Every page colour a screen under the blend was composed with, in order. */
    private val seen = mutableListOf<Color>()

    private fun ComposeUiTest.setScreen(reduceMotion: Boolean) {
        setContent {
            NightModeBlend(darkTheme = dark.value, reduceMotion = reduceMotion) { shownDark ->
                CompositionLocalProvider(LocalFrameDark provides shownDark) {
                    val page = frameColors().page
                    SideEffect { seen += page }
                    Box(Modifier.size(120.dp).background(page))
                }
            }
        }
        waitForIdle()
        // The frame drawn before the change, which the fade keeps as its picture.
        drawn()
    }

    private fun ComposeUiTest.drawn(): Color {
        val map = onRoot().captureToImage().toPixelMap()
        return map[map.width / 2, map.height / 2]
    }

    private fun Color.near(other: Color) =
        abs(red - other.red) <= 1.5f / 255 && abs(green - other.green) <= 1.5f / 255 && abs(blue - other.blue) <= 1.5f / 255

    private fun ComposeUiTest.drawnPerFrame(frames: Int): List<Color> {
        mainClock.autoAdvance = false
        runOnUiThread {
            dark.value = true
            Snapshot.sendApplyNotifications()
        }
        val perFrame = mutableListOf<Color>()
        repeat(frames) {
            mainClock.advanceTimeByFrame()
            perFrame += drawn()
        }
        return perFrame
    }

    @Test
    fun positiveControlTheCaptureReadsTheLightPageBeforeTheChange() = runComposeUiTest {
        setScreen(reduceMotion = false)
        assertTrue(drawn().near(light), "the light page is drawn: ${drawn()} vs $light")
    }

    @Test
    fun turningNightModeOnRecomposesOnceNotOnEveryFrameOfTheFade() = runComposeUiTest {
        setScreen(reduceMotion = false)
        assertEquals(light, seen.last())
        seen.clear()
        val perFrame = drawnPerFrame(30)
        println("NIGHT-FADE compositions during the fade: $seen; drawn luminance ${perFrame.map { it.luminance() }}")
        assertTrue(seen.isNotEmpty(), "positive control: composed again after the change")
        assertTrue(seen.all { it == light || it == darkEnd }, "every composition is at one end or the other: $seen")
        assertTrue(seen.size <= 2, "at most two compositions over the fade's 30 frames, not one a frame: ${seen.size}")
    }

    @Test
    fun theDrawnBlendGoesFromLightToDarkOverSeveralFramesNeverPastEitherEnd() = runComposeUiTest {
        setScreen(reduceMotion = false)
        val perFrame = drawnPerFrame(30)
        println("NIGHT-FADE drawn per frame (luminance): ${perFrame.map { it.luminance() }}")
        val lo = minOf(light.luminance(), darkEnd.luminance())
        val hi = maxOf(light.luminance(), darkEnd.luminance())
        perFrame.forEachIndexed { i, c ->
            assertTrue(c.luminance() >= lo - 0.005f, "frame $i: luminance ${c.luminance()} is below the darker end $lo")
            assertTrue(c.luminance() <= hi + 0.005f, "frame $i: luminance ${c.luminance()} is above the lighter end $hi")
        }
        val between = perFrame.filter { !it.near(light) && !it.near(darkEnd) }
        assertTrue(between.size >= 3, "at least three frames part-way between the ends: ${between.size} of ${perFrame.map { it.luminance() }}")
        perFrame.zipWithNext().forEachIndexed { i, (a, b) ->
            assertTrue(b.luminance() <= a.luminance() + 0.005f, "frame ${i + 1} is lighter than frame $i")
        }
        assertTrue(perFrame.last().near(darkEnd), "settled on the dark page within 30 frames: ${perFrame.last()}")
        assertEquals(darkEnd, seen.last())
    }

    @Test
    fun underReducedMotionEveryColourChangesAtOnce() = runComposeUiTest {
        setScreen(reduceMotion = true)
        seen.clear()
        val perFrame = drawnPerFrame(10)
        assertTrue(seen.isNotEmpty(), "composed again after the change")
        assertTrue(seen.all { it == light || it == darkEnd }, "only the two ends were ever composed: $seen")
        assertTrue(perFrame.all { it.near(light) || it.near(darkEnd) }, "only the two ends were ever drawn: $perFrame")
        assertTrue(perFrame.first().near(darkEnd), "dark from the first frame after the change: ${perFrame.first()}")
    }
}
