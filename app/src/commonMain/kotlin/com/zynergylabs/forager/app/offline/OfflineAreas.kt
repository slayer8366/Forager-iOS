package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.OfflineRegionSummary

/*
 * The owner, 2026-12-22 ("Show it so it can be deleted (Recommended)"; a step beyond Android): an area whose size the
 * iPhone cannot read is listed as a row of its own, with Delete, while the tile budget's read refuses (RECORD -404's
 * option (a)). App code only: `:shared` is Android's, pinned, and unchanged.
 */

/**
 * An area in the store whose size cannot be read: it reported nothing within the wait ([silent]), or its first report was
 * not a healthy one. [id] is the store's id (the Room row's, every row's); [name] is its Room row's name, else its stored
 * metadata's, else null.
 */
data class UnreadableArea(val id: Long, val name: String?, val silent: Boolean = true)

/** One read of the store for the Journal: what `listRegions` lists, the kept tiles (`readForBudget`'s), the unreadable areas. */
data class OfflineAreasRead(val regions: List<OfflineRegionSummary>, val keptUnlistedTiles: Long, val unreadable: List<UnreadableArea>)

/** A repository that can say which areas it cannot read (the iPhone's), in the same one read as its list. */
interface OfflineAreasReader {
    suspend fun readAreas(): Result<OfflineAreasRead>
}
