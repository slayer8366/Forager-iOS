package com.zynergylabs.forager.app.map

/*
 * P2 (RECORD -390; notes/ios-prebuild/2026-12-17-offline-maps.md, section 4.1 (a)): every address on the tile server is
 * built here at run time from one base, TILE_SERVER_BASE, which app/build.gradle.kts generates from FORAGER_TILE_BASE (the
 * placeholder when unset). So the base is the only URL-shaped string the app's binary carries: the P0 run (RECORD -392) found
 * a whole URL written as one constant kept whole in the binary. Paths carry no scheme. Never log a URL built here (RECORD
 * -212: logs must be kept from printing the address).
 */

/** Trail Map v4, the style Android downloads and draws offline areas in (Android's `map/TrailStyle.kt`, the path only). */
const val TRAIL_STYLE_PATH = "/style/trail-v4.json"

/** The address of [path] on the tile server: the base, then the path, joined at run time. */
fun tileServerUrl(path: String): String = listOf(TILE_SERVER_BASE, path).joinToString(separator = "")
