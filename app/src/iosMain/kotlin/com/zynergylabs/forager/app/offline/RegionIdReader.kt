package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.map.IOException
import org.maplibre.compose.offline.OfflinePack

/*
 * The area's id (the owner, 2026-12-18: "Read it carefully (Recommended)"; notes/ios-prebuild/2026-12-18-offline-region-id.md):
 * MapLibre's own region id, as Android's `offline_regions.id` is (RECORD -245's contract). MapLibre Compose 0.20.0 keeps it
 * internal (`OfflinePack.regionId`, OfflinePack.kt:18); its only readings are `toString()`, which begins
 * "OfflinePack(regionId=<id>, definition=" (OfflinePack.kt:52, the same text in 0.21.0 and 0.22.0), and `hashCode()`, which
 * is `regionId.hashCode()` (:50). This reads the first and refuses unless the second agrees, so a change to either in a new
 * version fails here, loudly, before any row is written. The text also carries the style URL: it is never logged, and no
 * message below quotes it.
 */

private val REGION_ID_PREFIX = Regex("^OfflinePack\\(regionId=(-?[0-9]{1,19}), ")

/** [pack]'s MapLibre region id; throws [IOException] unless its text and its hash agree. */
internal fun regionIdOf(pack: OfflinePack): Long = readRegionId(pack.toString(), pack.hashCode())

/**
 * The region id at the start of [text] (an `OfflinePack.toString()`), refused unless it is there, fits a Long, and its
 * `hashCode()` is [hash]. The messages never include [text].
 */
internal fun readRegionId(text: String, hash: Int): Long {
    val digits = REGION_ID_PREFIX.find(text)?.groupValues?.get(1)
        ?: throw IOException("the offline pack's text does not begin with its region id (${text.length} characters, not shown)")
    val id = digits.toLongOrNull()
        ?: throw IOException("the offline pack's region id does not fit a Long (${digits.length} digits)")
    if (id.hashCode() != hash) {
        throw IOException("the offline pack's region id read from its text does not match its hash; not used")
    }
    return id
}
