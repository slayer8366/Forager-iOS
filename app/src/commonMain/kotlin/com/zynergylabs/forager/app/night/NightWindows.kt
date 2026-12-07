package com.zynergylabs.forager.app.night

/** How many frames Night Mode waits for a first window to take its style before it logs (the review's S2). */
internal const val WINDOW_FRAMES = 60

/**
 * Puts [mode] on the app's windows through [apply] (it returns how many windows took it), trying again each frame
 * ([awaitFrame]) until at least one has, for up to [frames] frames. If none has by then it logs once and stops: a window
 * that appears later takes the style as it becomes visible (iOS: `NightModeLaunch.kt`'s observer), so nothing waits on this.
 * Returns the count from the last try.
 */
internal suspend fun applyToWindowsWithin(
    mode: AppThemeMode,
    apply: (AppThemeMode) -> Int,
    frames: Int,
    awaitFrame: suspend () -> Unit,
    log: (String) -> Unit,
): Int = apply(mode) // T: one try, no retry, no log
