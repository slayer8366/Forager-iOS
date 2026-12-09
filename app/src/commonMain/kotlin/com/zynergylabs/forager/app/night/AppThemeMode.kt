package com.zynergylabs.forager.app.night

/**
 * Night Mode (dispatch 2026-12-06-night-mode-ios; pre-build `docs/audits/2026-12-06-night-mode-ios.md`; the owner, RECORD
 * -331 "Port night mode" and -336): Android's three-way choice, its words and its order (`AppThemeMode.kt` and
 * `ThemeModeSection` at Forager pre-main 5ab4ed49f). Kept in iOS's `:app`, not `:shared`, until the planner asks for a
 * move (RECORD -336, N5).
 */
enum class AppThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM_DEFAULT("System Default"),
}

/** Whether the app draws dark: Light and Dark are the person's direct choice; only System Default follows the phone. */
fun resolveDark(mode: AppThemeMode, systemDark: Boolean): Boolean = when (mode) {
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK -> true
    AppThemeMode.SYSTEM_DEFAULT -> systemDark
}

/**
 * Where the choice is kept across restarts (Android's `AppThemePreferenceRepository`, synchronous here: iOS reads it before
 * the first frame, so there is no cold-launch wait). [read] gives System Default, Android's new-install default, when
 * nothing usable is stored; an implementation logs a stored value it cannot read.
 */
interface AppThemePreferences {
    fun read(): AppThemeMode
    fun write(mode: AppThemeMode)
}
