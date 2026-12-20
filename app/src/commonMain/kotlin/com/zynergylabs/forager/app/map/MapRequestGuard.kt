package com.zynergylabs.forager.app.map

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/*
 * P6b, the guard (the planner, 2026-12-20): this branch first puts real outside hosts in the app (Topo's and Street's tiles),
 * so under test no map request may reach one. Debug only, and only in a test launch (IosMapRequestGuard.kt says which): a
 * request is allowed under the tile base or a test's loopback bases, all read at run time; any other is redirected to the
 * tile base (on the placeholder, a name that never resolves) and its host counted for the probes' `outsideHostsRefused`.
 * Every UI test requires the count to be 0 at its end (FrameUITestCase), its control 1. No URL is ever logged.
 */

/** Whether [url] is outside every one of [allowedBases]: not a base itself, nor a base followed by a path, query or fragment. */
fun mapRequestRefused(url: String, allowedBases: List<String>): Boolean =
    allowedBases.none { base -> url == base || (url.startsWith(base) && url[base.length] in "/?#") }

/** [url]'s scheme and authority (host and port), what the guard counts. */
fun requestHost(url: String): String {
    val sep = url.indexOf("://")
    if (sep < 0) return url
    val rest = url.substring(sep + 3)
    val end = rest.indexOfFirst { it in "/?#" }.let { if (it < 0) rest.length else it }
    return url.substring(0, sep + 3) + rest.substring(0, end)
}

/** The refused hosts of one process, counted once each; thread-safe (MapLibre's network threads call [refuse]). */
class MapRequestGuard {
    private val hosts = MutableStateFlow<Set<String>>(emptySet())
    val refusedHosts: StateFlow<Set<String>> = hosts.asStateFlow()

    /** Where the line goes; the console in the app. */
    var log: (String) -> Unit = { println(it) }

    /** Counts [url]'s host, says so in a line with no URL, and returns where the request goes instead: [base]'s refusal path. */
    fun refuse(url: String, base: String): String {
        val host = requestHost(url)
        hosts.update { it + host }
        log("MAP GUARD: refused an outside host")
        return "$base/refused-outside-host"
    }

    companion object {
        /** The process's guard, read by the probes. */
        val process = MapRequestGuard()
    }
}
