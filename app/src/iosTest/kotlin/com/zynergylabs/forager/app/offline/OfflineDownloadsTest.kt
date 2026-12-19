package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTilesUsed
import com.zynergylabs.forager.app.domain.estimateServedOfflineTileCount
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.map.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** P5: the process's one download (OfflineDownloads) on a fake repository: Android's rules for the picker's download. */
@OptIn(ExperimentalCoroutinesApi::class)
class OfflineDownloadsTest {
    private class FakeRepository : OfflineMapRepository {
        var listed = mutableListOf<OfflineRegionSummary>()
        val downloads = mutableListOf<Pair<String, Region>>()
        var gate = CompletableDeferred<Result<Unit>>()
        var progress: ((Int, Int) -> Unit)? = null
        var pause: ((Boolean) -> Unit)? = null

        override suspend fun download(name: String, region: Region, onProgress: (Int, Int) -> Unit): Result<OfflineRegionSummary> =
            download(name, region, onProgress, {}, {})

        override suspend fun download(
            name: String,
            region: Region,
            onProgress: (downloaded: Int, total: Int) -> Unit,
            onRouteStep: () -> Unit,
            onPauseChanged: (paused: Boolean) -> Unit,
        ): Result<OfflineRegionSummary> {
            downloads += name to region
            progress = onProgress
            pause = onPauseChanged
            return gate.await().map { summary(listed.size + 1L, name, region).also { listed += it } }
        }

        override suspend fun deleteRegion(id: Long): Result<Unit> = Result.success(Unit)

        override suspend fun listRegions(): Result<List<OfflineRegionSummary>> = Result.success(listed.toList())
    }

    private class Picks : LastPickStore {
        var saved: Region? = null
        override fun load(): Region? = saved
        override fun save(region: Region) {
            saved = region
        }
    }

    private class Rig(val repo: FakeRepository, val picks: Picks, val downloads: OfflineDownloads, val ended: MutableList<Unit>)

    private fun TestScope.rig(repo: FakeRepository = FakeRepository()): Rig {
        val picks = Picks()
        val downloads = OfflineDownloads({ repo }, backgroundScope, picks)
        val ended = mutableListOf<Unit>()
        backgroundScope.launch { downloads.ended.collect { ended += it } }
        runCurrent()
        return Rig(repo, picks, downloads, ended)
    }

    private val area = Region(0.0, 0.0, 2)

    @Test
    fun overTheBudgetItIsRefusedBeforeAnyDownload() = runTest {
        val r = rig()
        r.repo.listed += (1L..3L).map { summary(it, "Big $it", Region(0.0, 0.0, OfflineMapRepository.MAX_RADIUS_KM)) }
        val remaining = OfflineMapRepository.TILE_COUNT_LIMIT - r.repo.listed.budgetTilesUsed()
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals(PickerStatus.Failed(budgetRefusal(estimateServedOfflineTileCount(area), remaining)), r.downloads.status.value)
        assertTrue(r.repo.downloads.isEmpty(), "a download was asked for over the budget")
        assertTrue(r.ended.isEmpty(), "a refusal is not a download's end")
    }

    @Test
    fun aDownloadShowsItsProgressSucceedsSavesThePickAndEndsOnce() = runTest {
        val r = rig()
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals("Starting download…", r.downloads.statusLine())
        r.repo.progress!!(7, 14)
        assertEquals("50%", r.downloads.statusLine())
        r.repo.pause!!(true)
        assertEquals("Paused · no signal · continues by itself", r.downloads.statusLine())
        r.repo.pause!!(false)
        assertEquals("50%", r.downloads.statusLine())
        r.repo.gate.complete(Result.success(Unit))
        runCurrent()
        assertEquals(PickerStatus.Succeeded, r.downloads.status.value)
        assertNull(r.downloads.statusLine())
        assertEquals(area, r.picks.saved)
        assertEquals(1, r.ended.size)
        assertEquals(1, r.downloads.areas.value.size, "the areas were not read again")
        assertEquals("Region 1", r.repo.downloads.single().first)
    }

    @Test
    fun aFailedDownloadSaysSoAndEndsOnceWithoutSavingThePick() = runTest {
        val r = rig()
        r.downloads.start("Ridge", area)
        runCurrent()
        r.repo.gate.complete(Result.failure(IOException("Offline map download failed (NotFound).")))
        runCurrent()
        assertEquals(PickerStatus.Failed("Couldn't download offline maps."), r.downloads.status.value)
        assertEquals("Couldn't download offline maps.", r.downloads.statusLine())
        assertNull(r.picks.saved)
        assertEquals(1, r.ended.size)
        assertEquals("Ridge", r.repo.downloads.single().first)
    }

    @Test
    fun oneDownloadAtATime() = runTest {
        val r = rig()
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertFalse(r.downloads.start("", area), "a second download started while one ran")
        assertEquals(1, r.repo.downloads.size)
        r.repo.gate.complete(Result.success(Unit))
        runCurrent()
        r.repo.gate = CompletableDeferred()
        assertTrue(r.downloads.start("", area), "no download could start after the first ended")
    }

    @Test
    fun aBlankNameTakesTheNextNumberOfTheAreasListed() = runTest {
        val r = rig()
        r.repo.listed += summary(1, "One", area)
        r.repo.listed += summary(2, "Two", area)
        r.downloads.start("  ", area)
        runCurrent()
        assertEquals("Region 3", r.repo.downloads.single().first)
    }

    @Test
    fun aStoreThatCannotOpenIsAFailedDownload() = runTest {
        val picks = Picks()
        val downloads = OfflineDownloads({ throw IOException("Couldn't open the database.") }, backgroundScope, picks)
        val ended = mutableListOf<Unit>()
        backgroundScope.launch { downloads.ended.collect { ended += it } }
        runCurrent()
        downloads.start("", area)
        runCurrent()
        assertEquals(PickerStatus.Failed("Couldn't download offline maps."), downloads.status.value)
        assertEquals(1, ended.size)
    }

    @Test
    fun theLastPickIsWhereThePickerOpens() = runTest {
        val r = rig()
        assertNull(r.downloads.lastPicked())
        r.picks.saved = area
        assertEquals(area, r.downloads.lastPicked())
    }
}

private fun summary(id: Long, name: String, region: Region) = OfflineRegionSummary(
    id = id, name = name, region = region, minZoom = 10.0, maxZoom = 15.0, tileCount = 10, sizeBytes = 1_000, createdAtEpochMillis = 1L,
)
