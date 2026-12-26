package com.zynergylabs.forager.app.night

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** S5 (the planner's seams, 2026-12-26): the Settings page's sections, in Android's order (`AvailabilitySettingsPages.kt:195-215`). */
enum class SettingsSection(val slotName: String) {
    UNITS("units"),
    NIGHT_MODE("nightMode"),
    NIGHT_MAPS("nightMaps"),
    MAP("map"),
    BACKUP("backup"),
    SOURCES_AND_CREDITS("sourcesAndCredits"),
}

/**
 * S5: the Settings page as an ordered list of section slots, each a `@Composable () -> Unit` installed once, and the footer,
 * pinned below the scrolling list as Android has it (`AvailabilitySettingsPages.kt:99-116`). An empty slot draws nothing
 * (-409: no row is shown disabled). Two more slots fill the pages under Settings: [sourcesAndCreditsPage] (piece D) and
 * [openSourcePage] (piece F); their pages and the rows that push them are the navigation's. One installer per slot, as the
 * frame's slots: a second, different install is refused, logged ("SETTINGS SLOT: ...") and kept in [refusals]; setting a
 * slot to null empties it. Main thread only.
 */
class SettingsSlots {
    private val refused = mutableStateListOf<String>()

    /** Every refused second install, in order, by slot name. */
    val refusals: List<String> get() = refused.toList()

    private inner class Single(private val name: String) {
        var value: (@Composable () -> Unit)? by mutableStateOf(null)
            private set

        fun install(next: (@Composable () -> Unit)?) {
            val now = value
            when {
                next == null -> value = null
                now == null -> value = next
                now !== next -> {
                    refused += name
                    println("SETTINGS SLOT: a second install of '$name' was refused; the first installer's is kept")
                }
            }
        }
    }

    private val sections = SettingsSection.entries.associateWith { Single(it.slotName) }
    private val footerSlot = Single("footer")
    private val sourcesPage = Single("sourcesAndCreditsPage")
    private val openSource = Single("openSourcePage")

    private fun section(s: SettingsSection) = sections.getValue(s)

    var units: (@Composable () -> Unit)?
        get() = section(SettingsSection.UNITS).value
        set(v) = section(SettingsSection.UNITS).install(v)
    var nightMode: (@Composable () -> Unit)?
        get() = section(SettingsSection.NIGHT_MODE).value
        set(v) = section(SettingsSection.NIGHT_MODE).install(v)
    var nightMaps: (@Composable () -> Unit)?
        get() = section(SettingsSection.NIGHT_MAPS).value
        set(v) = section(SettingsSection.NIGHT_MAPS).install(v)
    var map: (@Composable () -> Unit)?
        get() = section(SettingsSection.MAP).value
        set(v) = section(SettingsSection.MAP).install(v)
    var backup: (@Composable () -> Unit)?
        get() = section(SettingsSection.BACKUP).value
        set(v) = section(SettingsSection.BACKUP).install(v)
    var sourcesAndCredits: (@Composable () -> Unit)?
        get() = section(SettingsSection.SOURCES_AND_CREDITS).value
        set(v) = section(SettingsSection.SOURCES_AND_CREDITS).install(v)

    /** Below the scrolling list, always in view (Android's footer, "Build N · <version name>": piece E). */
    var footer: (@Composable () -> Unit)?
        get() = footerSlot.value
        set(v) = footerSlot.install(v)

    /** The Sources & credits page's content, under its title and above its "Open-source software" row (piece D). */
    var sourcesAndCreditsPage: (@Composable () -> Unit)?
        get() = sourcesPage.value
        set(v) = sourcesPage.install(v)

    /** The Open-source software page's content, under its title (piece F). */
    var openSourcePage: (@Composable () -> Unit)?
        get() = openSource.value
        set(v) = openSource.install(v)

    /** The filled sections, in order; an empty one is left out. */
    fun filledInOrder(): List<Pair<SettingsSection, @Composable () -> Unit>> =
        SettingsSection.entries.mapNotNull { s -> section(s).value?.let { s to it } }
}

/** The slots as the navigation fills them: Night Mode's section (built, RECORD -336) and the "Sources & credits" row. */
fun standardSettingsSlots(night: NightModeState, tools: ToolsState): SettingsSlots = SettingsSlots().apply {
    nightMode = { NightModeSection(night) }
    sourcesAndCredits = { SourcesAndCreditsRow(tools) }
}
