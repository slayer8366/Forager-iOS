package com.zynergylabs.forager.app.frame

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * What later pieces plug into the frame (pre-builds: the map frame's section 5; part 2's section 1). Every slot draws nothing
 * until it is filled; each can be set after launch, on the main thread: the process has one, `mapFrameSlots()` on iOS.
 *
 * **One installer per slot, except the keyed ones** (the review's S1). [quickSettings] and [mapLayers] hold keyed sections in a
 * stable order, so several pieces fill them side by side ([addQuickSettings], [addMapLayers], [addMapContent]); so do the
 * map's tap listeners ([addMapTapListener]) and the probe's extras ([addProbeExtra]). Every other slot takes one installer:
 * a second, different install is refused, said in the log ("FRAME SLOT: ...") and kept in [refusals], and the first stays.
 * Setting a slot to null empties it, so its installer can take it back out.
 */
class MapFrameSlots(
    clusterPill: (@Composable (onLeftSide: Boolean) -> Unit)? = null,
    topCard: (@Composable () -> Unit)? = null,
    mapLayers: (@Composable () -> Unit)? = null,
    eveningLines: (@Composable () -> Unit)? = null,
    quickSettings: FrameQuickSettings? = null,
    journal: (@Composable (contentPadding: PaddingValues) -> Unit)? = null,
    landscapeClusterPill: (@Composable (onLeftSide: Boolean) -> Unit)? = null,
    toolsPage: (@Composable () -> Unit)? = null,
) {
    private val refused = mutableStateListOf<String>()

    /** Every refused second install, in order, by slot name: what the log said. */
    val refusals: List<String> get() = refused.toList()

    private inner class Single<T : Any>(private val name: String, first: T?) {
        var value: T? by mutableStateOf(first)
            private set

        fun install(next: T?) {
            val now = value
            when {
                next == null -> value = null
                now == null -> value = next
                now !== next -> {
                    refused += name
                    println("FRAME SLOT: a second install of '$name' was refused; the first installer's is kept")
                }
            }
        }
    }

    private val pill = Single("clusterPill", clusterPill)
    private val card = Single("topCard", topCard)
    private val evening = Single("eveningLines", eveningLines)
    private val journalSlot = Single("journal", journal)
    private val landscapePill = Single("landscapeClusterPill", landscapeClusterPill)
    private val tools = Single("toolsPage", toolsPage)
    private val add = Single<FrameClusterAdd>("clusterAdd", null)
    private val overlay = Single<@Composable FrameMapOverlayScope.() -> Unit>("mapOverlay", null)

    /** Under the cluster's buttons, inside its container (-305 Q1, "In the cluster"): Record above Return. One installer. */
    var clusterPill: (@Composable (onLeftSide: Boolean) -> Unit)?
        get() = pill.value
        set(v) = pill.install(v)

    /** Inside the strip's card, under a 1 dp line (Android's portrait navigation info). One installer. */
    var topCard: (@Composable () -> Unit)?
        get() = card.value
        set(v) = card.install(v)

    /** Step 2 (-321): the evening lines, under the position line inside the strip. One installer. */
    var eveningLines: (@Composable () -> Unit)?
        get() = evening.value
        set(v) = evening.install(v)

    /**
     * Step 4 (-338 Q1): the Journal page's content, under its title. [contentPadding] holds the safe area's sides and the
     * room above the tab bar, so a list may scroll under the bar's edge and still end above it. One installer.
     */
    var journal: (@Composable (contentPadding: PaddingValues) -> Unit)?
        get() = journalSlot.value
        set(v) = journalSlot.install(v)

    /**
     * The pill turned sideways for the landscape L (part 2's pre-build 2; Android's `landscapePill`), under the bar, its
     * outer end flush with the bar's outer edge: Record under the bar's column, Return inboard. One installer.
     */
    var landscapeClusterPill: (@Composable (onLeftSide: Boolean) -> Unit)?
        get() = landscapePill.value
        set(v) = landscapePill.install(v)

    /**
     * P2 (RECORD -390): the frame's base style. false (the default, and every product launch today) draws A2-2's local
     * style; true loads the tile server's style by its URL ([frameBaseStyle]), which P6 will use. Set at launch only, before
     * the map is composed; today only by the `frame-server-style` argument in a debug build.
     */
    var baseStyleFromServer: Boolean by mutableStateOf(false)

    /**
     * P6b: the user's chosen map type (`UserDefaultsMapTypeChoice` on iOS), which the Layers row's panel shows and sets; null
     * (no Layers row) until the launch installs it. Set at launch only.
     */
    var mapTypeChoice: MapTypeChoice? by mutableStateOf(null)

    /**
     * P6b (the planner's seam): the map type the frame draws. Until P6c wires its switch here it is [mapTypeChoice]'s
     * `chosen`; P6c feeds it Trail while it draws from the downloads with no signal. Set at launch only.
     */
    var shownMapType: StateFlow<MapType> by mutableStateOf(MutableStateFlow(MAP_TYPE_DEFAULT))

    /**
     * P6b (the planner's seam for P6c): whether the map draws Trail from the downloads (no signal with a downloaded area,
     * Android's `drawsFromDownloads`); false until P6c feeds it. Trail is then drawn from the store even after a fallback, and
     * a failed style never falls back. Set at launch only.
     */
    var drawsFromDownloads: StateFlow<Boolean> by mutableStateOf(MutableStateFlow(false))

    /** P6c: the no-signal state after the rule's delays (false until the launch wires it), for the probe. */
    var noSignal: StateFlow<Boolean> by mutableStateOf(MutableStateFlow(false))

    /** P6c: whether a downloaded area holds tiles (false until the launch wires it), for the probe. */
    var hasDownloadedArea: StateFlow<Boolean> by mutableStateOf(MutableStateFlow(false))

    /**
     * P6c: the last no-signal line logged ([logNoSignal]), for the UI tests' probe. Its own log, as Android's tag
     * NoSignalTrailMap is its own: the map types' last line ([mapTypeLog]) is left to P6b's lines.
     */
    var noSignalLog: String by mutableStateOf("none")
        private set

    /** P6c: logs [line] under Android's tag, and keeps it for the probe. */
    fun logNoSignal(line: String) {
        println("$NO_SIGNAL_LOG_TAG: $line")
        noSignalLog = line
    }

    /** P6c, the UI tests' fake signal only (`fake-signal`, debug): its state; null with the real watch. */
    var fakeSignal: StateFlow<Boolean>? by mutableStateOf(null)

    /** P6b: the last map type line logged ([logMapTypes]), for the UI tests' probe. */
    var mapTypeLog: String by mutableStateOf("none")
        private set

    /** P6b: logs [line] as Android's map type lines are logged, and keeps it for the probe. */
    fun logMapTypes(line: String) {
        println("MAP TYPES: $line")
        mapTypeLog = line
    }

    /** P6b: Trail Map's fallback, one per process (the process has one slots); P6c calls its `onSignalReturned`. */
    val trailFallback = TrailFallback(::logMapTypes)

    /** P6b: whether the phone asks for reduced motion (night mode's reading); the map type panel then only fades. */
    var reduceMotion: () -> Boolean = { false }

    /** The Tools tab's page in place of the empty one (night mode's Settings row, RECORD -336). One installer. */
    var toolsPage: (@Composable () -> Unit)?
        get() = tools.value
        set(v) = tools.install(v)

    /**
     * Step 6 (F-W 1): the map bar's "+" row, its last row after Layers (Android's `MapIconBar.kt:156-166, 212`), in portrait
     * and in the landscape L, filled with Android's add accent. No row while empty. One installer.
     */
    var clusterAdd: FrameClusterAdd?
        get() = add.value
        set(v) = add.install(v)

    /**
     * Step 6 (F-W 2): content over the map and under the chrome (the strip, the cluster, the message bar, the tab bar or
     * rail, the panels and the sheet), on the Maps tab only, given [FrameMapOverlayScope]: the tile, the centre pin, the
     * bubble. It takes only the touches its own controls take; the rest reach the map. One installer.
     */
    var mapOverlay: (@Composable FrameMapOverlayScope.() -> Unit)?
        get() = overlay.value
        set(v) = overlay.install(v)

    // The keyed slots.

    private val quickSections = mutableStateListOf<KeyedSection<FrameQuickSettings>>()
    private val layerSections = mutableStateListOf<KeyedSection<@Composable () -> Unit>>()

    init {
        quickSettings?.let { addQuickSettings(LEGACY_KEY, 0, it) }
        mapLayers?.let { addMapLayers(LEGACY_KEY, 0, it) }
    }

    /**
     * Puts [section] in the three-dot panel under [key], or replaces this key's own section; sections show by [order], then
     * key. Step 2's settings and any later piece's sit side by side.
     */
    fun addQuickSettings(key: String, order: Int, section: FrameQuickSettings) = quickSections.put(key, order, section)

    /** Takes [key]'s section out of the panel; with none left the button goes and an open panel closes. */
    fun removeQuickSettings(key: String) {
        quickSections.removeAll { it.key == key }
    }

    /** The panel's sections, in their order. */
    val quickSettingsSections: List<FrameQuickSettings> get() = quickSections.map { it.value }

    /** Adds [layers] to the map under [key] (above the base style, below the dot), by [order] then key; replaces [key]'s own. */
    fun addMapLayers(key: String, order: Int, layers: @Composable () -> Unit) = layerSections.put(key, order, layers)

    fun removeMapLayers(key: String) {
        layerSections.removeAll { it.key == key }
    }

    /** Every piece's map layers, in their order. */
    val mapLayerSections: List<@Composable () -> Unit> get() = layerSections.map { it.value }

    /**
     * Step 6 (F-W 3): [content] (sources and layers; a layer's own `onClick` and `hitPadding` give per-layer taps) drawn in
     * [band]'s place in the map's fixed order ([MapContentBand]); replaces [key]'s own. Taken out with [removeMapLayers].
     */
    fun addMapContent(key: String, band: MapContentBand, content: @Composable () -> Unit) = addMapLayers(key, band.order, content)

    private val tapListeners = mutableStateListOf<KeyedSection<(FrameMapTap) -> Boolean>>()

    /**
     * Step 6 (F-W 3): [listener] hears every tap on the map that no layer took (an empty tap: a bubble closes on it, Android's
     * `MapTapHandler.kt` `onPlainTap`), and returns whether it took it; replaces [key]'s own. With no listener the map's taps
     * are left exactly as they are ([frameMapInteractions]).
     */
    fun addMapTapListener(key: String, listener: (FrameMapTap) -> Boolean) = tapListeners.put(key, 0, listener)

    fun removeMapTapListener(key: String) {
        tapListeners.removeAll { it.key == key }
    }

    val hasMapTapListeners: Boolean get() = tapListeners.isNotEmpty()

    /** An empty tap, told to every listener in key order (each may close its own); whether any took it. */
    fun mapTapped(tap: FrameMapTap): Boolean {
        var taken = false
        for (l in tapListeners.toList()) if (l.value(tap)) taken = true
        return taken
    }

    private val probeExtras = mutableStateListOf<KeyedSection<() -> String>>()

    /**
     * Step 6 (F-W 4): [text] ("name=value" pairs, ';' between them, none of either inside a value) appended to the UI tests'
     * `frame.probe` label, by key; replaces [key]'s own. Read only while the probe is drawn (test mode), so a piece may add it
     * at any time; it costs nothing outside the tests.
     */
    fun addProbeExtra(key: String, text: () -> String) = probeExtras.put(key, 0, text)

    fun removeProbeExtra(key: String) {
        probeExtras.removeAll { it.key == key }
    }

    /** Every probe extra's text in key order, ';' between them; "" with none. */
    fun probeExtrasText(): String = probeExtras.joinToString(";") { it.value() }

    /**
     * The three-dot button and its panel as one piece installing one section (part 2's first seam). Kept so a caller that
     * sets it compiles; it is one installer's section under its own key, refused on a second, different install as the
     * single slots are. Reading it gives that section, if set.
     */
    var quickSettings: FrameQuickSettings?
        get() = quickSections.firstOrNull { it.key == LEGACY_KEY }?.value
        set(v) = installLegacy(quickSections, "quickSettings", v)

    /** Map layers as one piece installing one section (the map frame's first seam); as [quickSettings]. */
    var mapLayers: (@Composable () -> Unit)?
        get() = layerSections.firstOrNull { it.key == LEGACY_KEY }?.value
        set(v) = installLegacy(layerSections, "mapLayers", v)

    private fun <T : Any> installLegacy(list: MutableList<KeyedSection<T>>, name: String, v: T?) {
        val now = list.firstOrNull { it.key == LEGACY_KEY }?.value
        when {
            v == null -> list.removeAll { it.key == LEGACY_KEY }
            now == null -> list.put(LEGACY_KEY, 0, v)
            now !== v -> {
                refused += name
                println("FRAME SLOT: a second install of '$name' was refused; the first installer's is kept")
            }
        }
    }

    private companion object {
        const val LEGACY_KEY = "(the slot's own)"
    }
}

private class KeyedSection<T>(val key: String, val order: Int, val value: T)

private fun <T> MutableList<KeyedSection<T>>.put(key: String, order: Int, value: T) {
    removeAll { it.key == key }
    add(KeyedSection(key, order, value))
    sortWith(compareBy<KeyedSection<T>>({ it.order }, { it.key }))
}

/** One section of the three-dot panel: its share of the button's label and mark, and what it shows (-321 Q4). */
class FrameQuickSettings(
    /** VoiceOver's label; Android's is "Quick settings" (`MapQuickSettings.kt:145`), ", Back by set" added while one is. */
    val label: () -> String = { "Quick settings" },
    /** A dot at the button's corner (Android's, while a Back by time is set). */
    val marked: () -> Boolean = { false },
    val content: @Composable FrameQuickSettingsScope.() -> Unit,
)

/** What the panel's content may do: close the panel. It stays open after a choice otherwise, as Android's. */
interface FrameQuickSettingsScope {
    fun close()
}
