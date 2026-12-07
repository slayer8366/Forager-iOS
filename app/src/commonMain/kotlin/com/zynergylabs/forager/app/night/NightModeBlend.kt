package com.zynergylabs.forager.app.night

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/*
 * The Night Mode fade, ported from Android's `ui/theme/ColorSchemeFade.kt` (`NightModeBlend`, Forager pre-main 5ab4ed49f;
 * Forager RECORD -651 "Fade the colours", -652 "fast and smooth, and not ceremonial and boring", rebuilt for -752).
 *
 * The change recomposes once. When the dark value changes, the screen as last drawn is kept as a picture; the colours switch
 * at once underneath it; the picture is held for the switch's frame and the next, then fades out on [NIGHT_FADE_SPEC]. The
 * fade is drawing only, never a colour part-way between the two looks, so it cannot recompose the app on every frame (the
 * S22's one muddy middle frame) and cannot draw darker than the darker end. Under reduced motion there is no picture and no
 * fade. If the picture fails or takes longer than [SNAPSHOT_TIMEOUT_MS], the change is made at once and logged, never
 * silently. The first composition is at the end already, so the app opens in its colours with no fade.
 *
 * The map is a UIKit view under Compose, which a Compose picture cannot hold (Android's SurfaceView has the same gap): over
 * the map the picture holds the chrome only. Night Mode does not restyle the map (Night Maps does, on Android; not on iOS
 * until the real tiles, RECORD -336).
 */

/**
 * Android's spring is Material 3's expressive fast-effects spec (`MotionTokens.nightModeFadeSpec`). iOS has no Material,
 * so its values are written out: damping ratio 1, stiffness 3800, as Android's framework resources and Material's published
 * expressive tokens give them (not read from Compose Material's own source here).
 */
internal fun <T> nightFadeSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 3800f)

/** How long taking the picture may take before the change is made at once instead (logged), as Android's. */
internal const val SNAPSHOT_TIMEOUT_MS = 250L

/**
 * [content] drawn in [darkTheme]'s look, fading from the previous one when [darkTheme] changes. [content] is handed the look
 * to draw now, which lags [darkTheme] by the frame the picture takes.
 */
@Composable
fun NightModeBlend(
    darkTheme: Boolean,
    reduceMotion: Boolean,
    log: (String) -> Unit = { println("NIGHT: $it") },
    content: @Composable (shownDark: Boolean) -> Unit,
) {
    var shownDark by remember { mutableStateOf(darkTheme) }
    val recording = rememberGraphicsLayer()
    var outgoing by remember { mutableStateOf<ImageBitmap?>(null) }
    val outgoingAlpha = remember { Animatable(0f) }
    val drawDark = if (reduceMotion) darkTheme else shownDark
    if (reduceMotion) SideEffect { shownDark = darkTheme }
    LaunchedEffect(darkTheme, reduceMotion) {
        if (darkTheme == shownDark || reduceMotion) return@LaunchedEffect
        val picture = try {
            withTimeoutOrNull(SNAPSHOT_TIMEOUT_MS) { recording.toImageBitmap() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("Could not keep the screen as a picture for the night-mode fade; changing at once. ($e)")
            null
        }
        if (picture == null) {
            log("No picture of the screen for the night-mode fade (failed or timed out); changed at once.")
            shownDark = darkTheme
            return@LaunchedEffect
        }
        outgoing = picture
        outgoingAlpha.snapTo(1f)
        shownDark = darkTheme
        try {
            // The switch's frame (the one recomposition) and the one after it, under the full picture.
            withFrameNanos { }
            withFrameNanos { }
            outgoingAlpha.animateTo(0f, nightFadeSpec())
        } finally {
            outgoing = null
        }
    }
    Box(
        Modifier.drawWithContent {
            recording.record { this@drawWithContent.drawContent() }
            drawLayer(recording)
            val picture = outgoing
            if (picture != null) drawImage(picture, alpha = outgoingAlpha.value.coerceIn(0f, 1f))
        },
    ) {
        // PLANT (app-night-mode-plant, never merged): the content composed again on every frame of the fade, as the blend
        // before Forager RECORD -752 recomposed the app each frame. Predicted red: NightModeBlendTest's composition count.
        key(outgoingAlpha.value) { content(drawDark) }
    }
}
