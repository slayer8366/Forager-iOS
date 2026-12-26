package com.zynergylabs.forager.app.night

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The chosen Night Mode: read once from [preferences] when made (one per process), shown at once when chosen, then stored,
 * as Android's `onThemeModeChanged` does. Main thread only.
 */
class NightModeState(private val preferences: AppThemePreferences) {
    var mode by mutableStateOf(preferences.read())
        private set

    fun choose(chosen: AppThemeMode) {
        if (chosen == mode) return
        mode = chosen
        preferences.write(chosen)
    }
}

/** The Tools page's own title, the word on the first pushed page's back button. */
const val TOOLS_TITLE = "Tools"

/**
 * The pages the Tools tab pushes, three deep (step 5, piece B; the designer's 2026-12-26 proposal, 3.5): each with its title
 * (Android's words), its tags, and the page it is pushed from ([parent]; null: the Tools page).
 */
enum class ToolsPageId(val title: String, val tag: String, val backTag: String, val parent: ToolsPageId?) {
    SETTINGS("Settings", "settings.page", "settings.back", null),
    SOURCES_AND_CREDITS("Sources & credits", "sources.page", "sources.back", SETTINGS),
    OPEN_SOURCE("Open-source software", "opensource.page", "opensource.back", SOURCES_AND_CREDITS),
}

/** The back button's words on [page]: the title of the page below it (the iPhone's back button). */
fun backTitleOf(page: ToolsPageId): String = page.parent?.title ?: TOOLS_TITLE

/**
 * What the Tools tab shows (field rule 5: a tab change or a rebuild keeps it): the pages pushed over the Tools page, in
 * order, each pushed only from its parent (Tools > Settings > Sources & credits > Open-source software), and each page's
 * scroll, kept while the page is on the stack (Back from Sources & credits lands on Settings where it was left, as Android's
 * `AvailabilitySettingsPages.kt:86-88` hoists it). A re-tap of the Tools tab goes back to the Tools page ([popToRoot]).
 */
class ToolsState {
    var stack: List<ToolsPageId> by mutableStateOf(emptyList())
        private set

    val top: ToolsPageId? get() = stack.lastOrNull()

    private val scrolls = mutableMapOf<ToolsPageId, ScrollState>()

    /** Pushes [page] if the page on top is its parent; returns whether it did. A newly pushed page starts at its top. */
    fun push(page: ToolsPageId): Boolean {
        if (page.parent != top || page in stack) return false
        scrolls.remove(page)
        stack = stack + page
        return true
    }

    /** One page back; nothing at the Tools page. */
    fun pop() {
        if (stack.isNotEmpty()) stack = stack.dropLast(1)
    }

    /** Back to the Tools page (the Tools tab's re-tap). */
    fun popToRoot() {
        stack = emptyList()
    }

    /** S4 (the planner's seams): Settings alone on the stack, at its top (the settings-reset notice's "Settings"). */
    fun openSettingsAtTop() {
        stack = listOf(ToolsPageId.SETTINGS)
        scrolls[ToolsPageId.SETTINGS] = ScrollState(0)
    }

    /** [page]'s scroll, the same one while it stays on the stack. */
    fun scrollOf(page: ToolsPageId): ScrollState = scrolls.getOrPut(page) { ScrollState(0) }

    /** Whether Settings is pushed (the first page); setting it false goes back to the Tools page. */
    var settingsOpen: Boolean
        get() = stack.isNotEmpty()
        set(open) {
            if (open) {
                if (stack.isEmpty()) push(ToolsPageId.SETTINGS)
            } else {
                popToRoot()
            }
        }

    /** Where the Settings page stands: 0 in place, 1 off to the right (read by the UI tests' probe). */
    var settingsOffsetFraction by mutableFloatStateOf(1f)

    /** Where the top page stands (1 with no page pushed), for the UI tests' probe: a page is at rest at 0. */
    var topOffsetFraction by mutableFloatStateOf(1f)
}
