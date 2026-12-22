package com.zynergylabs.forager.app.journal

import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTilesUsed
import com.zynergylabs.forager.app.domain.remainingOfflineTileBudget
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.FrameMessageDuration
import com.zynergylabs.forager.app.frame.FrameMessages
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The Offline maps list (P4): the read, the pending delete with Undo ended by the message bar's own end (Android's
 * `AvailabilityOfflineRegionDeletes`), the budget counting the pending area, Stale, and the read again on a download's end.
 * Through the state's own entry points, with the frame's real message queue. On the simulator.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class OfflineMapsStateTest {
    private object Texts : JournalTexts {
        override fun dateTime(epochMillis: Long) = "DATE($epochMillis)"
        override val unit = DistanceUnit.KILOMETERS
        override val decimalSeparator = '.'
    }

    private val day = 86_400_000L

    private fun area(id: Long, radiusKm: Int = 5, at: Long = 0L) = OfflineRegionSummary(
        id = id,
        name = "Area $id",
        region = Region(lat = 0.01 * id, lng = 0.01 * id, radiusKm = radiusKm),
        minZoom = OfflineMapRepository.MIN_ZOOM,
        maxZoom = OfflineMapRepository.MAX_ZOOM,
        tileCount = 1,
        sizeBytes = 1_000_000L,
        createdAtEpochMillis = at,
    )

    private class Repo(var areas: List<OfflineRegionSummary>) : OfflineMapRepository {
        var reads = 0
        var readFails = false
        var deleteFails = false
        val deleted = mutableListOf<Long>()

        override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit) =
            Result.failure<OfflineRegionSummary>(IllegalStateException("test"))

        override suspend fun download(name: String, region: Region, onProgress: (downloaded: Int, total: Int) -> Unit, onRouteStep: () -> Unit) =
            download(name, region, onProgress)

        override suspend fun download(
            name: String,
            region: Region,
            onProgress: (downloaded: Int, total: Int) -> Unit,
            onRouteStep: () -> Unit,
            onPauseChanged: (paused: Boolean) -> Unit,
        ) = download(name, region, onProgress)

        override suspend fun listRegions(): Result<List<OfflineRegionSummary>> {
            reads++
            return if (readFails) Result.failure(IllegalStateException("test")) else Result.success(areas)
        }

        /** The tiles of areas the store keeps on disk unlisted, in every budget read. */
        var kept = 0L

        /** Set: the budget's read fails (an area of unknown size, say) while the listing succeeds. */
        var budgetFails = false

        override suspend fun readForBudget(): Result<OfflineBudgetRead> =
            if (budgetFails) Result.failure(IllegalStateException("test: an area did not report")) else listRegions().map { OfflineBudgetRead(it, kept) }

        override suspend fun deleteRegion(id: Long): Result<Unit> {
            if (deleteFails) return Result.failure(IllegalStateException("test"))
            deleted += id
            areas = areas.filter { it.id != id }
            return Result.success(Unit)
        }
    }

    private class Rig(scope: TestScope, areas: List<OfflineRegionSummary>, var now: Long = 0L) {
        val repo = Repo(areas)
        val messages = FrameMessages()
        val state = OfflineMapsState(
            repository = { repo },
            messages = messages,
            texts = Texts,
            scope = scope,
            now = { now },
            log = {},
        )

        fun endBar() = messages.current?.let { messages.expire(it) }
    }

    @Test
    fun theListIsWhatTheRepositoryListsAndNothingBeforeARead() = runTest {
        val rig = Rig(this, listOf(area(1), area(2)))
        assertNull(rig.state.shown)
        rig.state.load()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), rig.state.shown?.map { it.id })
        assertNull(rig.state.errorMessage)
    }

    @Test
    fun aDeleteHidesTheRowAndPostsOfflineMapDeletedWithUndoForTheLongTime() = runTest {
        val rig = Rig(this, listOf(area(1), area(2)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete(1L)
        advanceUntilIdle()
        assertEquals(listOf(2L), rig.state.shown?.map { it.id })
        val bar = rig.messages.current?.message
        assertEquals(OFFLINE_MAP_DELETED, bar?.text)
        assertEquals(UNDO, bar?.actionLabel)
        assertEquals(FrameMessageDuration.LONG, bar?.duration)
        assertEquals(emptyList(), rig.repo.deleted, "the delete was written before its bar ended")
    }

    @Test
    fun undoBringsTheRowBackAndDeletesNothing() = runTest {
        val rig = Rig(this, listOf(area(1), area(2)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete(1L)
        rig.messages.performAction()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), rig.state.shown?.map { it.id })
        assertEquals(emptyList(), rig.repo.deleted)
    }

    @Test
    fun theBarsEndWritesTheDeleteOnceAndTheListIsReadAgain() = runTest {
        val rig = Rig(this, listOf(area(1), area(2)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete(1L)
        val readsBefore = rig.repo.reads
        rig.endBar()
        advanceUntilIdle()
        assertEquals(listOf(1L), rig.repo.deleted)
        assertEquals(listOf(2L), rig.state.shown?.map { it.id })
        assertTrue(rig.repo.reads > readsBefore, "the list was not read again after the delete")
        rig.endBar()
        advanceUntilIdle()
        assertEquals(listOf(1L), rig.repo.deleted, "written twice")
    }

    @Test
    fun aSecondDeleteEndsTheFirstsBarWhichWritesTheFirst() = runTest {
        val rig = Rig(this, listOf(area(1), area(2), area(3)))
        rig.state.load(); advanceUntilIdle()
        rig.state.delete(1L)
        rig.state.delete(2L)
        advanceUntilIdle()
        assertEquals(listOf(1L), rig.repo.deleted, "the first was not written when the second was asked for")
        assertEquals(listOf(3L), rig.state.shown?.map { it.id })
        assertEquals(OFFLINE_MAP_DELETED, rig.messages.current?.message?.text)
    }

    @Test
    fun aFailedDeleteBringsTheRowBackWhereItWasAndSaysSo() = runTest {
        val rig = Rig(this, listOf(area(1), area(2), area(3)))
        rig.state.load(); advanceUntilIdle()
        rig.repo.deleteFails = true
        rig.state.delete(2L)
        rig.endBar()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L), rig.state.shown?.map { it.id })
        assertEquals(OFFLINE_DELETE_FAILED, rig.state.errorMessage)
    }

    @Test
    fun aFailedReadKeepsTheRowsAndSaysSo() = runTest {
        val rig = Rig(this, listOf(area(1)))
        rig.state.load(); advanceUntilIdle()
        rig.repo.readFails = true
        rig.state.load(); advanceUntilIdle()
        assertEquals(listOf(1L), rig.state.shown?.map { it.id })
        assertEquals(OFFLINE_READ_FAILED, rig.state.errorMessage)
        rig.repo.readFails = false
        rig.state.load(); advanceUntilIdle()
        assertNull(rig.state.errorMessage, "a good read left the failure line")
    }

    /**
     * RECORD -404 (the shared gate): the budget line counts the areas the store keeps on disk unlisted too, by the read's
     * keptUnlistedTiles, as Android's (`tilesUsed = offlineRegions.budgetTilesUsed() + offlineKeptUnlistedTiles`), in the
     * same words; and the figure is the shared remainingOfflineTileBudget's other side.
     */
    @Test
    fun theBudgetLineCountsTheAreasKeptOnDiskUnlisted() = runTest {
        val areas = listOf(area(1, radiusKm = 3))
        val rig = Rig(this, areas)
        rig.repo.kept = 1_234L
        rig.state.load(); advanceUntilIdle()
        assertEquals(areas.budgetTilesUsed() + 1_234L, rig.state.tilesUsed, "the kept areas' tiles are not counted")
        assertEquals(OfflineMapRepository.TILE_COUNT_LIMIT - remainingOfflineTileBudget(areas, 1_234L), rig.state.tilesUsed)
        assertEquals("Tile budget: ${areas.budgetTilesUsed() + 1_234L} / 6000", tileBudgetLine(rig.state.tilesUsed))
    }

    /**
     * The planner's ruling (point 3, option (a)): when only the budget's read fails, the Journal's list is the listing's,
     * unchanged and with no failure line; the kept areas' tiles stay those of the last good budget read.
     */
    @Test
    fun aFailedBudgetReadLeavesTheListToTheListingAndKeepsTheLastKeptTiles() = runTest {
        val rig = Rig(this, listOf(area(1, radiusKm = 3)))
        rig.repo.kept = 500L
        rig.state.load(); advanceUntilIdle()
        rig.repo.areas = listOf(area(1, radiusKm = 3), area(2, radiusKm = 3))
        rig.repo.kept = 900L
        rig.repo.budgetFails = true
        rig.state.load(); advanceUntilIdle()
        assertEquals(listOf(1L, 2L), rig.state.shown?.map { it.id }, "the list is not the listing's")
        assertNull(rig.state.errorMessage, "a failure line while the listing succeeded")
        assertEquals(rig.repo.areas.budgetTilesUsed() + 500L, rig.state.tilesUsed, "the kept tiles are not the last good read's")
    }

    @Test
    fun theBudgetCountsEveryAreaByItsEstimateThePendingOneIncluded() = runTest {
        val areas = listOf(area(1, radiusKm = 3), area(2, radiusKm = 8))
        val rig = Rig(this, areas)
        rig.state.load(); advanceUntilIdle()
        val all = areas.budgetTilesUsed()
        assertTrue(all > 0)
        assertEquals(all, rig.state.tilesUsed)
        rig.state.delete(2L)
        advanceUntilIdle()
        assertEquals(all, rig.state.tilesUsed, "the pending area's tiles are still on disk and still count")
        rig.endBar()
        advanceUntilIdle()
        assertEquals(listOf(areas[0]).budgetTilesUsed(), rig.state.tilesUsed, "a written delete still counted")
    }

    @Test
    fun anAreaIsStaleFromSixtyDays() = runTest {
        val rig = Rig(this, emptyList())
        val region = area(1, at = 0L)
        rig.now = 60 * day - 1
        assertFalse(rig.state.isStale(region), "stale a moment before 60 days")
        rig.now = 60 * day
        assertTrue(rig.state.isStale(region), "not stale at 60 days")
    }

    @Test
    fun eachDownloadsEndReadsTheListAgain() = runTest {
        val rig = Rig(this, listOf(area(1)))
        val ended = MutableSharedFlow<Unit>()
        val follow = launch { rig.state.follow(ended) }
        advanceUntilIdle()
        rig.repo.areas = listOf(area(1), area(2))
        ended.emit(Unit)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), rig.state.shown?.map { it.id })
        follow.cancel()
    }
}
