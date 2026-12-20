package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTileCount
import com.zynergylabs.forager.app.domain.model.Region
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Offline maps list's words (P4), Android's at Forager pre-main (`OfflineRegionsList.kt`, `AvailabilityPureFunctions.kt`). */
class OfflineMapsTextsTest {
    private class Texts(override val unit: DistanceUnit, override val decimalSeparator: Char = '.') : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
    }

    private fun area(radiusKm: Int = 8, bytes: Long = 18_800_000L, at: Long = 0L) = OfflineRegionSummary(
        id = 5L,
        name = "Region 5",
        region = Region(lat = 45.37364, lng = -121.69594, radiusKm = radiusKm),
        minZoom = OfflineMapRepository.MIN_ZOOM,
        maxZoom = OfflineMapRepository.MAX_ZOOM,
        tileCount = 999,
        sizeBytes = bytes,
        createdAtEpochMillis = at,
    )

    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    @Test
    fun theSizeIsMegabytesToOnePlaceWithThePhonesSeparator() {
        assertEquals("18.8 MB", offlineSizeLabel(18_800_000L))
        assertEquals("18,8 MB", offlineSizeLabel(18_800_000L, ','))
        assertEquals("1.0 MB", offlineSizeLabel(999_999L))
        assertEquals("0.0 MB", offlineSizeLabel(0L))
        assertEquals("2.5 MB", offlineSizeLabel(2_450_000L))
    }

    @Test
    fun howLongAgoIsAndroidsCoarseWords() {
        val now = 100 * day
        assertEquals("just now", relativeTimeLabel(now, now))
        assertEquals("just now", relativeTimeLabel(now - 59_999L, now))
        assertEquals("just now", relativeTimeLabel(now + hour, now), "a time in the future")
        assertEquals("1 minute ago", relativeTimeLabel(now - minute, now))
        assertEquals("59 minutes ago", relativeTimeLabel(now - 59 * minute, now))
        assertEquals("1 hour ago", relativeTimeLabel(now - hour, now))
        assertEquals("23 hours ago", relativeTimeLabel(now - 23 * hour - 59 * minute, now))
        assertEquals("1 day ago", relativeTimeLabel(now - day, now))
        assertEquals("61 days ago", relativeTimeLabel(now - 61 * day, now))
    }

    @Test
    fun aRowsLineIsNameRadiusSizeAndWhenInBothUnits() {
        val now = 11 * hour
        assertEquals(
            listOf("Region 5", "8 km radius", "18.8 MB", "downloaded 11 hours ago"),
            offlineRowParts(area(), Texts(DistanceUnit.KILOMETERS), now),
        )
        assertEquals(
            listOf("Region 5", "5 mi radius", "18,8 MB", "downloaded 11 hours ago"),
            offlineRowParts(area(), Texts(DistanceUnit.MILES, ','), now),
        )
    }

    @Test
    fun theBudgetLineIsUsedOfSixThousand() {
        assertEquals("Tile budget: 0 / 6000", tileBudgetLine(0L))
        assertEquals("Tile budget: 1234 / 6000", tileBudgetLine(1234L))
    }

    @Test
    fun theDetailsAreAndroidsFieldsInAndroidsOrder() {
        val region = area(at = 0L)
        assertEquals(
            listOf(
                "Radius" to "8 km",
                "Centre" to "45.3736, -121.6959",
                "Tiles" to region.budgetTileCount().toString(),
                "Size" to "18.8 MB",
                "Downloaded" to "DATE(0) (2 days ago)",
            ),
            offlineDetailsFields(region, Texts(DistanceUnit.KILOMETERS), 2 * day),
        )
    }

    @Test
    fun theWordsAreAndroids() {
        assertEquals("Downloaded Maps", DOWNLOADED_MAPS_HEADING)
        assertEquals("No maps downloaded yet. Pan the map to an area and tap Download Maps.", EMPTY_OFFLINE_MAPS_LINE)
        assertEquals("Offline map deleted", OFFLINE_MAP_DELETED)
        assertEquals("Couldn't delete that region.", OFFLINE_DELETE_FAILED)
        assertEquals("Couldn't read offline regions.", OFFLINE_READ_FAILED)
        assertEquals("Delete Ridge", offlineDeleteLabel("Ridge"))
        assertEquals("Details for Ridge", offlineDetailsLabel("Ridge"))
        assertEquals("Stale", STALE_LABEL)
    }
}
