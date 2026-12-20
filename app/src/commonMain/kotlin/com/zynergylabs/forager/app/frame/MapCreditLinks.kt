package com.zynergylabs.forager.app.frame

/*
 * The map's credits list, as Android's "i" opens it (MapLibre's attribution dialog, built from each style source's own
 * "attribution": ui/map/SightingsMapLayout.kt:139-142, ui/map/Basemap.kt:89-90). Trail Map v4's sources declare
 * (map-style/forager-street-v4.json:289, :308, Forager pre-main 970abaac5):
 *   <a href="https://github.com/protomaps/basemaps">Protomaps</a> © <a href="https://osm.org/copyright">OpenStreetMap</a>
 *   Heights: USGS 3DEP; NRCan MRDEM
 * The owner, 2026-12-20: "As Android, links too (Recommended)". Each link opens in the phone's browser, through the system.
 * The two links are the only URLs in the app's own sources outside the GPX namespaces; the network tripwire allows exactly
 * these two lines (tools/network-tripwire.py, CREDIT_LINK_URLS), by this file's name and their whole text.
 */
internal const val PROTOMAPS_BASEMAPS_URL = "https://github.com/protomaps/basemaps"
internal const val OSM_COPYRIGHT_URL = "https://osm.org/copyright"

/** A part of a credit line: its words, and the page it links to with that link's VoiceOver label, if it is a link. */
data class CreditPart(val text: String, val link: String? = null, val linkLabel: String? = null)

/** Trail Map's credits, line by line, in the style's order. */
val TRAIL_MAP_CREDIT_LINES: List<List<CreditPart>> = listOf(
    listOf(
        CreditPart("Protomaps", PROTOMAPS_BASEMAPS_URL, "Protomaps basemaps, opens in the browser"),
        CreditPart(" © "),
        CreditPart("OpenStreetMap", OSM_COPYRIGHT_URL, "OpenStreetMap copyright, opens in the browser"),
    ),
    listOf(CreditPart("Heights: USGS 3DEP; NRCan MRDEM")),
)

/** A credit line's words, as the style declares them less its HTML. */
fun creditLineText(parts: List<CreditPart>): String = parts.joinToString("") { it.text }

/** Opens [url] in the phone's browser (UIApplication's open; no web view in the app). */
expect fun openMapCreditLink(url: String)
