package com.zynergylabs.forager.app.night

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import com.zynergylabs.forager.app.frame.LocalFrameDark

/**
 * The app's one Night Mode root (Android's `ForagerTheme` with `MainActivity`'s resolution): the chosen mode resolved
 * against the phone, faded on a change ([NightModeBlend]), and handed to every screen below as [LocalFrameDark], which
 * `frameColors()` reads. [applyToWindow] puts the mode on the window (iOS: `overrideUserInterfaceStyle`), so the status
 * bar, the keyboard and system alerts match the app; it says whether a window took it, and is tried again on the next
 * frames until one does (the window may not exist at the first composition).
 */
@Composable
fun NightModeRoot(
    state: NightModeState,
    reduceMotion: Boolean,
    applyToWindow: (AppThemeMode) -> Boolean,
    content: @Composable () -> Unit,
) {
    val mode = state.mode
    LaunchedEffect(mode) {
        var tries = 0
        while (!applyToWindow(mode) && tries++ < WINDOW_TRIES) withFrameNanos { }
    }
    val dark = resolveDark(mode, isSystemInDarkTheme())
    NightModeBlend(dark, reduceMotion) { shownDark ->
        CompositionLocalProvider(LocalFrameDark provides shownDark) { content() }
    }
}

private const val WINDOW_TRIES = 60
