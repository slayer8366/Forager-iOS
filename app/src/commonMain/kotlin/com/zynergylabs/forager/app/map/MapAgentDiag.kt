package com.zynergylabs.forager.app.map

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/*
 * P6b's User-Agent diagnosis (the planner, 2026-12-21; app 50688639117: every map request carried MapLibre's own agent).
 * Debug and test only, and off unless a test launch turns it on ([enabled]): it changes nothing the map does. It counts the
 * calls to our header hook and to the URL rewrite, keeps the header names the hook returned last (never a value, so the
 * contact stays out of logs), and reads maplibre-compose's log for what became of the header hook at registration.
 * The frame's probe shows [text].
 */
object MapAgentDiag {
    /** On only in a debug test launch (MainViewController); never in the product. */
    var enabled: Boolean = false

    /**
     * A header our hook adds in test launches only, "hook", to show the hook's headers reach the wire (the planner,
     * 2026-12-21; app 50709622270's control). Not a contact, not a value of the product's.
     */
    const val PROBE_HEADER = "X-Forager-Probe"

    /** [headers] as the hook returns them: unchanged unless [enabled], else with the probe header. */
    fun probeHeaders(headers: Map<String, String>): Map<String, String> =
        if (!enabled) headers else headers + (PROBE_HEADER to "hook")

    /**
     * Whether the library's network layer took the app's agent (iosApp's MapNetworkAgent.swift, at launch): "set", or
     * "absent: <why>"; "not tried" before it reports. Shown in the probe whatever [enabled] is (it is set before the probe).
     */
    var agentManager: String = "not tried"
        set(value) {
            field = value
            publish()
        }

    private data class State(
        val agentCalls: Int = 0,
        val agentLast: String = "none",
        val rewriteCalls: Int = 0,
        val hook: String = "unknown",
        val lines: List<String> = emptyList(),
    )

    private val state = MutableStateFlow(State())

    /** The probe's fields: agentCalls, agentLast, agentHook, agentLog, rewriteCalls. */
    val text: StateFlow<String> get() = textFlow
    private val textFlow = MutableStateFlow(render(State()))

    /** Our header hook returned [names]. */
    fun onHeaders(names: Collection<String>) {
        if (!enabled) return
        state.update { it.copy(agentCalls = it.agentCalls + 1, agentLast = names.sorted().joinToString(",").ifEmpty { "none" }) }
        publish()
    }

    /** The URL rewrite ran once. */
    fun onRewrite() {
        if (!enabled) return
        state.update { it.copy(rewriteCalls = it.rewriteCalls + 1) }
        publish()
    }

    /**
     * One line of maplibre-compose's log ([message], and its throwable's [cause] if any). Settles the hook's fate: declined
     * (maplibre-compose's "declined the header transform", MlnFfiRequestHooks.kt:26-31), the runtime failed, or the runtime
     * was created with no decline logged (accepted as far as the log shows); keeps the last 5 lines naming a header, a
     * transform or a decline.
     */
    fun onLog(message: String, cause: String?) {
        if (!enabled) return
        val line = clean(message + (cause?.let { ": $it" } ?: ""))
        val lower = message.lowercase()
        state.update { s ->
            val hook = when {
                "declined the header transform" in lower -> "declined: $line"
                "the maplibre runtime failed" in lower -> "failed: $line"
                "created the maplibre runtime" in lower && s.hook == "unknown" -> "accepted (runtime created, no decline logged)"
                else -> s.hook
            }
            val keep = listOf("header", "transform", "declined").any { it in lower }
            s.copy(hook = hook, lines = if (keep) (s.lines + line).takeLast(5) else s.lines)
        }
        publish()
    }

    private fun publish() {
        textFlow.value = render(state.value)
    }

    private fun render(s: State): String =
        "agentManager=${clean(agentManager)};agentCalls=${s.agentCalls};agentLast=${s.agentLast};agentHook=${clean(s.hook)}" +
            ";agentLog=${if (s.lines.isEmpty()) "none" else s.lines.joinToString(" | ")};rewriteCalls=${s.rewriteCalls}"

    /** No probe separator inside a value. */
    private fun clean(text: String): String = text.replace(';', ',').replace('=', '-')
}
