package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.data.local.OfflineRegionDao
import com.zynergylabs.forager.app.data.local.OfflineRegionEntity
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.model.GeoBoundingBox
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.map.IOException
import com.zynergylabs.forager.app.map.RegionMetadata
import com.zynergylabs.forager.app.map.encodeRegionMetadata
import com.zynergylabs.forager.app.map.toRegionMetadata
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/**
 * P3 (RECORD -390): the iPhone adapter's rules, Android's (`MapLibreOfflineMapRepository.kt`), on a fake store and a fake
 * table, in virtual time. The real store is OfflineStoreUITests' (the loopback server, as P0).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class IosOfflineMapRepositoryTest {
    private class FakePack(override val id: Long, override val styleUrl: String, var meta: ByteArray?) : StoredPack {
        override val metadata: ByteArray? get() = meta
        val flow = MutableStateFlow<PackProgress>(PackProgress.NotReported)
        override val progress: StateFlow<PackProgress> = flow
    }

    private class FakeStore : PackStore {
        val packs = mutableListOf<FakePack>()
        val calls = mutableListOf<String>()
        var nextId = 1L
        var failPacks = false

        override suspend fun packs(): List<StoredPack> {
            if (failPacks) throw IOException("Couldn't read the offline areas.", IllegalStateException("the store's own failure"))
            return packs.toList()
        }

        override suspend fun create(styleUrl: String, bounds: GeoBoundingBox, minZoom: Double, maxZoom: Double, metadata: ByteArray): StoredPack {
            calls += "create"
            return FakePack(nextId++, styleUrl, metadata).also { packs += it }
        }

        override fun resume(pack: StoredPack) {
            calls += "resume ${pack.id}"
        }

        override fun pause(pack: StoredPack) {
            calls += "pause ${pack.id}"
        }

        override suspend fun delete(pack: StoredPack) {
            calls += "delete ${pack.id}"
            packs.removeAll { it.id == pack.id }
        }

        override suspend fun setMetadata(pack: StoredPack, metadata: ByteArray) {
            calls += "metadata ${pack.id}"
            (pack as FakePack).meta = metadata
        }

        fun pack(id: Long) = packs.single { it.id == id }
    }

    private class FakeDao : OfflineRegionDao {
        val rows = mutableMapOf<Long, OfflineRegionEntity>()
        val calls = mutableListOf<String>()

        override suspend fun getAll(): List<OfflineRegionEntity> = rows.values.toList()

        override suspend fun getById(id: Long): OfflineRegionEntity? = rows[id]

        override suspend fun getForDay(dayStartInclusive: Long, dayEndExclusive: Long): List<OfflineRegionEntity> =
            rows.values.filter { it.createdAtEpochMillis in dayStartInclusive until dayEndExclusive }

        override suspend fun upsert(region: OfflineRegionEntity) {
            calls += "upsert ${region.id}"
            rows[region.id] = region
        }

        override suspend fun deleteById(id: Long) {
            calls += "delete row $id"
            rows.remove(id)
        }
    }

    private val area = Region(0.0, 0.0, 2)
    private val limit = 300_000L

    private class Harness(val store: FakeStore, val dao: FakeDao, val foreground: MutableStateFlow<Boolean>, val warnings: MutableList<String>, val repo: IosOfflineMapRepository)

    private fun TestScope.harness(): Harness {
        val store = FakeStore()
        val dao = FakeDao()
        val foreground = MutableStateFlow(true)
        val warnings = mutableListOf<String>()
        val repo = IosOfflineMapRepository(store, dao, { "style" }, foreground, { testScheduler.currentTime }, { warnings += it }, pauseLimitMs = limit, reportWaitMs = 1_000L)
        return Harness(store, dao, foreground, warnings, repo)
    }

    private fun healthy(done: Long, of: Long, complete: Boolean = done == of) =
        PackProgress.Healthy(done, of, completedTiles = done, completedBytes = done * 100, complete = complete, downloading = !complete)

    @Test
    fun aDownloadCreatesPausedResumesWaitsThenWritesTheMetadataAndTheRow() = runTest {
        val h = harness()
        advanceTimeBy(5_000)
        val result = async { h.repo.download("Area", area) { _, _ -> } }
        runCurrent()
        assertEquals(listOf("create", "resume 1"), h.store.calls, "created, then resumed")
        assertNotNull(h.store.pack(1).metadata?.toRegionMetadata()).also { assertEquals(0L, it.downloadedAtEpochMillis, "placeholder first") }
        assertTrue(h.dao.rows.isEmpty(), "no row before completion")
        h.store.pack(1).flow.value = healthy(3, 10)
        runCurrent()
        h.store.pack(1).flow.value = healthy(10, 10)
        val summary = result.await().getOrThrow()
        assertEquals(1L, summary.id)
        assertEquals(10, summary.tileCount)
        assertEquals(1_000L, summary.sizeBytes)
        val written = assertNotNull(h.store.pack(1).metadata?.toRegionMetadata())
        assertEquals(RegionMetadata("Area", area, OfflineMapRepository.MIN_ZOOM, OfflineMapRepository.MAX_ZOOM, summary.createdAtEpochMillis), written)
        assertTrue(summary.createdAtEpochMillis > 0)
        assertEquals("Area", h.dao.rows[1L]?.name)
        assertTrue(h.repo.inFlightIds().isEmpty())
    }

    @Test
    fun aFinalErrorDeletesTheHalfDoneAreaAndFailsWithAnIOException() = runTest {
        val h = harness()
        val result = async { h.repo.download("Area", area) { _, _ -> } }
        runCurrent()
        h.store.pack(1).flow.value = healthy(2, 10)
        runCurrent()
        h.store.pack(1).flow.value = PackProgress.Error(pausable = false, reason = "NotFound")
        val failure = result.await().exceptionOrNull()
        assertIs<IOException>(failure)
        assertTrue("delete 1" in h.store.calls, "the half-done area was not deleted")
        assertTrue(h.store.packs.isEmpty())
        assertTrue(h.dao.rows.isEmpty())
        assertTrue(h.repo.inFlightIds().isEmpty())
    }

    @Test
    fun aConnectionErrorPausesAndProgressContinuesIt() = runTest {
        val h = harness()
        val paused = mutableListOf<Boolean>()
        val result = async { h.repo.download("Area", area, { _, _ -> }, {}, { paused += it }) }
        runCurrent()
        h.store.pack(1).flow.value = healthy(2, 10)
        runCurrent()
        h.store.pack(1).flow.value = PackProgress.Error(pausable = true, reason = "Connection")
        runCurrent()
        advanceTimeBy(limit - 1_000)
        runCurrent()
        h.store.pack(1).flow.value = healthy(3, 10)
        runCurrent()
        assertEquals(listOf(true, false), paused)
        h.store.pack(1).flow.value = healthy(10, 10)
        assertTrue(result.await().isSuccess)
    }

    @Test
    fun aPauseWithNoProgressGivesUpAfterTheLimitAndDeletes() = runTest {
        val h = harness()
        val result = async { h.repo.download("Area", area) { _, _ -> } }
        runCurrent()
        h.store.pack(1).flow.value = PackProgress.Error(pausable = true, reason = "Connection")
        runCurrent()
        advanceTimeBy(limit + 1)
        val failure = result.await().exceptionOrNull()
        assertIs<IOException>(failure)
        assertTrue(failure.message.orEmpty().contains("without progress"))
        assertTrue(h.store.packs.isEmpty(), "the half-done area was not deleted")
    }

    @Test
    fun aListingWhileDownloadingNeverDeletesTheAreaInFlight() = runTest {
        val h = harness()
        val result = async { h.repo.download("Area", area) { _, _ -> } }
        runCurrent()
        h.store.pack(1).flow.value = healthy(2, 10)
        runCurrent()
        val listed = h.repo.listRegions().getOrThrow()
        assertTrue(listed.isEmpty(), "an incomplete area was shown")
        assertTrue(h.store.packs.any { it.id == 1L }, "the area in flight was deleted by a listing")
        h.store.pack(1).flow.value = healthy(10, 10)
        assertTrue(result.await().isSuccess)
    }

    @Test
    fun aListingDeletesAnAbandonedHalfDoneAreaAndShowsACompleteOne() = runTest {
        val h = harness()
        val done = FakePack(5, "style", RegionMetadata("Done", area, 10.0, 15.0, 1_000L).encodeRegionMetadata()).also { it.flow.value = healthy(4, 4) }
        val abandoned = FakePack(6, "style", RegionMetadata("Gone", area, 10.0, 15.0, 0L).encodeRegionMetadata()).also { it.flow.value = healthy(1, 4) }
        h.store.packs += listOf(done, abandoned)
        h.dao.rows[5L] = OfflineRegionEntity(5, "Done", 0.0, 0.0, 2, 10.0, 15.0, 1_000L)
        val listed = h.repo.listRegions().getOrThrow()
        assertEquals(listOf(5L), listed.map { it.id })
        assertTrue("delete 6" in h.store.calls)
        assertEquals("style", listed.single().styleUrl)
    }

    /**
     * RECORD -404: the budget's read is the listing through the shared reconcileOfflineRegionsForBudget: an incomplete area
     * kept on disk unlisted (it has a row) counts its stored tiles; the listed area is listed, as by listRegions.
     */
    @Test
    fun theBudgetReadCountsTheTilesOfAnAreaKeptOnDiskUnlisted() = runTest {
        val h = harness()
        val done = FakePack(5, "style", RegionMetadata("Done", area, 10.0, 15.0, 1_000L).encodeRegionMetadata()).also { it.flow.value = healthy(4, 4) }
        val kept = FakePack(6, "style", RegionMetadata("Kept", area, 10.0, 15.0, 2_000L).encodeRegionMetadata()).also { it.flow.value = healthy(3, 10) }
        h.store.packs += listOf(done, kept)
        h.dao.rows[5L] = OfflineRegionEntity(5, "Done", 0.0, 0.0, 2, 10.0, 15.0, 1_000L)
        h.dao.rows[6L] = OfflineRegionEntity(6, "Kept", 0.0, 0.0, 2, 10.0, 15.0, 2_000L)
        val read = h.repo.readForBudget().getOrThrow()
        assertEquals(listOf(5L), read.regions.map { it.id })
        assertEquals(3L, read.keptUnlistedTiles, "the kept area's stored tiles are not counted")
        assertEquals(listOf(5L), h.repo.listRegions().getOrThrow().map { it.id })
    }

    /**
     * The planner's ruling on the pre-build note's point 3, option (a): an area that reports nothing within the wait (10 s
     * by default, here in virtual time) has an unknown size, so the budget's read fails (the shared IOException, its cause
     * named, no path); the listing still succeeds and lists what it can.
     */
    @Test
    fun aPackSilentForTheWholeWaitFailsTheBudgetReadButNotTheListing() = runTest {
        val h = harness()
        val repo = IosOfflineMapRepository(h.store, h.dao, { "style" }, h.foreground, { testScheduler.currentTime }, { h.warnings += it }, pauseLimitMs = limit)
        val done = FakePack(5, "style", RegionMetadata("Done", area, 10.0, 15.0, 1_000L).encodeRegionMetadata()).also { it.flow.value = healthy(4, 4) }
        val silent = FakePack(7, "style", RegionMetadata("Quiet", area, 10.0, 15.0, 2_000L).encodeRegionMetadata())
        h.store.packs += listOf(done, silent)
        h.dao.rows[5L] = OfflineRegionEntity(5, "Done", 0.0, 0.0, 2, 10.0, 15.0, 1_000L)
        h.dao.rows[7L] = OfflineRegionEntity(7, "Quiet", 0.0, 0.0, 2, 10.0, 15.0, 2_000L)
        val start = testScheduler.currentTime
        val read = repo.readForBudget()
        assertTrue(testScheduler.currentTime - start >= 10_000L, "the wait was not the 10 s default")
        val error = read.exceptionOrNull()
        assertIs<IOException>(error, "a silent area did not fail the budget read: $read")
        assertTrue(error.message.orEmpty().contains("did not report"), "the cause is not named: ${error.message}")
        assertFalse(error.message.orEmpty().contains("/"), "a path in the message: ${error.message}")
        assertEquals(listOf(5L), repo.listRegions().getOrThrow().map { it.id }, "the listing changed")
        assertFalse(h.store.calls.any { it.startsWith("delete") })
    }

    /** The ruling's point 2: a first report that is an error leaves the size unknown too: the budget's read fails the same way. */
    @Test
    fun aPackWhoseFirstReportIsAnErrorFailsTheBudgetReadButNotTheListing() = runTest {
        val h = harness()
        val done = FakePack(5, "style", RegionMetadata("Done", area, 10.0, 15.0, 1_000L).encodeRegionMetadata()).also { it.flow.value = healthy(4, 4) }
        val failing = FakePack(8, "style", RegionMetadata("Errs", area, 10.0, 15.0, 2_000L).encodeRegionMetadata())
            .also { it.flow.value = PackProgress.Error(pausable = true, reason = "NotFound") }
        h.store.packs += listOf(done, failing)
        h.dao.rows[5L] = OfflineRegionEntity(5, "Done", 0.0, 0.0, 2, 10.0, 15.0, 1_000L)
        h.dao.rows[8L] = OfflineRegionEntity(8, "Errs", 0.0, 0.0, 2, 10.0, 15.0, 2_000L)
        val error = h.repo.readForBudget().exceptionOrNull()
        assertIs<IOException>(error, "an area whose first report is an error did not fail the budget read")
        assertTrue(error.message.orEmpty().contains("error"), "the cause is not named: ${error.message}")
        assertEquals(listOf(5L), h.repo.listRegions().getOrThrow().map { it.id }, "the listing changed")
    }

    // The owner, 2026-12-22, "Show it so it can be deleted (Recommended)": the areas of unknown size, as rows.

    /** A silent pack is named in the one read as an unreadable area, by its Room row's name; the list is unchanged. */
    @Test
    fun aSilentPackIsReadAsAnUnreadableAreaNamedByItsRow() = runTest {
        val h = harness()
        val done = FakePack(5, "style", RegionMetadata("Done", area, 10.0, 15.0, 1_000L).encodeRegionMetadata()).also { it.flow.value = healthy(4, 4) }
        val silent = FakePack(7, "style", RegionMetadata("Meta name", area, 10.0, 15.0, 2_000L).encodeRegionMetadata())
        h.store.packs += listOf(done, silent)
        h.dao.rows[5L] = OfflineRegionEntity(5, "Done", 0.0, 0.0, 2, 10.0, 15.0, 1_000L)
        h.dao.rows[7L] = OfflineRegionEntity(7, "Quiet", 0.0, 0.0, 2, 10.0, 15.0, 2_000L)
        val read = h.repo.readAreas().getOrThrow()
        assertEquals(listOf(5L), read.regions.map { it.id })
        assertEquals(listOf(UnreadableArea(7, "Quiet", silent = true)), read.unreadable)
    }

    /** No Room row: the name is the pack's metadata's; none readable: no name (the row says "Unreadable area"). */
    @Test
    fun anUnreadableAreasNameFallsBackToItsMetadataThenToNone() = runTest {
        val h = harness()
        h.store.packs += FakePack(7, "style", RegionMetadata("Meta name", area, 10.0, 15.0, 2_000L).encodeRegionMetadata())
        h.store.packs += FakePack(8, "style", null)
        h.store.packs += FakePack(9, "style", byteArrayOf(1, 2, 3))
        val read = h.repo.readAreas().getOrThrow()
        assertEquals(
            listOf(UnreadableArea(7, "Meta name", true), UnreadableArea(8, null, true), UnreadableArea(9, null, true)),
            read.unreadable,
        )
        assertEquals("Unreadable area", com.zynergylabs.forager.app.journal.unreadableAreaTitle(read.unreadable[1].name))
    }

    /**
     * A first report that is an error, on a pack the shared reconciliation deletes as never finished (no row, placeholder
     * metadata): it is gone after that read, so it is no row and does not block; the budget read succeeds.
     */
    @Test
    fun anErrorFirstPackThatNeverFinishedIsDeletedNotListedAndDoesNotBlock() = runTest {
        val h = harness()
        h.store.packs += FakePack(8, "style", RegionMetadata("Half", area, 10.0, 15.0, 0L).encodeRegionMetadata())
            .also { it.flow.value = PackProgress.Error(pausable = true, reason = "NotFound") }
        assertTrue(h.repo.readForBudget().isSuccess, "a never-finished pack, deleted by this read, still blocks")
        assertTrue("delete 8" in h.store.calls)
        val read = h.repo.readAreas().getOrThrow()
        assertTrue(read.unreadable.isEmpty(), "a pack deleted by the read is listed as unreadable: ${read.unreadable}")
    }

    /** The row's delete reaches the store by id (no report needed); after it the budget read succeeds again. */
    @Test
    fun deletingAnUnreadableAreaReachesTheStoreAndTheBudgetReadSucceedsAgain() = runTest {
        val h = harness()
        h.store.packs += FakePack(7, "style", null)
        h.dao.rows[7L] = OfflineRegionEntity(7, "Quiet", 0.0, 0.0, 2, 10.0, 15.0, 2_000L)
        assertTrue(h.repo.readForBudget().isFailure)
        h.repo.deleteRegion(7).getOrThrow()
        assertTrue("delete 7" in h.store.calls, "the delete did not reach the store")
        assertNull(h.dao.rows[7L])
        assertTrue(h.repo.readForBudget().isSuccess, "the budget read still fails after the delete")
    }

    @Test
    fun aStoreThatCannotBeReadIsAFailedBudgetRead() = runTest {
        val h = harness()
        h.store.failPacks = true
        assertTrue(h.repo.readForBudget().isFailure, "a failed store read is not a failed budget read")
    }

    @Test
    fun anAreaMapLibreHasNotReportedIsKeptNotShownAndNotDeleted() = runTest {
        val h = harness()
        h.store.packs += FakePack(7, "style", RegionMetadata("Quiet", area, 10.0, 15.0, 0L).encodeRegionMetadata())
        val listed = h.repo.listRegions().getOrThrow()
        assertTrue(listed.isEmpty())
        assertFalse(h.store.calls.any { it.startsWith("delete") })
        assertTrue(h.warnings.any { it.contains("no progress reported") })
    }

    @Test
    fun leavingTheAppPausesComingBackResumesAndTheClockWaits() = runTest {
        val h = harness()
        val result = async { h.repo.download("Area", area) { _, _ -> } }
        runCurrent()
        h.store.pack(1).flow.value = PackProgress.Error(pausable = true, reason = "Connection")
        runCurrent()
        h.foreground.value = false
        runCurrent()
        advanceTimeBy(limit * 3)
        runCurrent()
        assertFalse(result.isCompleted, "the give-up clock ran while the app was away")
        h.foreground.value = true
        runCurrent()
        assertEquals(listOf("create", "resume 1", "pause 1", "resume 1"), h.store.calls)
        h.store.pack(1).flow.value = healthy(10, 10)
        assertTrue(result.await().isSuccess)
    }

    @Test
    fun deleteRemovesTheAreaThenTheRow() = runTest {
        val h = harness()
        h.store.packs += FakePack(9, "style", null)
        h.dao.rows[9L] = OfflineRegionEntity(9, "Nine", 0.0, 0.0, 2, 10.0, 15.0, 1L)
        h.repo.deleteRegion(9).getOrThrow()
        assertEquals(listOf("delete 9"), h.store.calls)
        assertEquals(listOf("delete row 9"), h.dao.calls)
        assertNull(h.dao.rows[9L])
    }

    @Test
    fun aStoreFailureIsTheSharedIOExceptionWithItsCause() = runTest {
        val h = harness()
        h.store.failPacks = true
        val failure = h.repo.listRegions().exceptionOrNull()
        assertIs<IOException>(failure)
        assertNotNull(failure.cause)
    }

    @Test
    fun storeCallWrapsAnyOtherFailureWithItsCause() = runTest {
        val cause = IllegalStateException("native")
        val failure = runCatching { storeCall("read the offline areas") { throw cause } }.exceptionOrNull()
        assertIs<IOException>(failure)
        assertEquals("Couldn't read the offline areas.", failure.message)
        assertEquals(cause, failure.cause)
    }
}
