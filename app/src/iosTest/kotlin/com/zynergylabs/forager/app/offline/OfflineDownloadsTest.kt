package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.OfflineBudgetRead
import com.zynergylabs.forager.app.domain.OfflineDownloadDecision
import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.OfflineRegionSummary
import com.zynergylabs.forager.app.domain.budgetTilesUsed
import com.zynergylabs.forager.app.domain.estimateServedOfflineTileCount
import com.zynergylabs.forager.app.domain.remainingOfflineTileBudget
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

        /** The tiles of areas the store keeps on disk unlisted, in every budget read. */
        var kept = 0L

        override suspend fun readForBudget(): Result<OfflineBudgetRead> = listRegions().map { OfflineBudgetRead(it, kept) }

        /** Set: every listing fails with it. */
        var listFailure: Throwable? = null

        /** Each listing takes the first gate left, if any, and waits on it; its answer is the list as it was when asked. */
        val listGates = ArrayDeque<CompletableDeferred<Unit>>()
        var listReads = 0

        override suspend fun listRegions(): Result<List<OfflineRegionSummary>> {
            listReads++
            val asked = listed.toList()
            val failure = listFailure
            listGates.removeFirstOrNull()?.await()
            return if (failure != null) Result.failure(failure) else Result.success(asked)
        }
    }

    private class Picks : LastPickStore {
        var saved: Region? = null
        override fun load(): Region? = saved
        override fun save(region: Region) {
            saved = region
        }
    }

    private class Rig(
        val repo: FakeRepository,
        val picks: Picks,
        val downloads: OfflineDownloads,
        val ended: MutableList<Unit>,
        val logged: MutableList<String>,
    ) {
        /** Set: opening the repository throws it. */
        var openFailure: Throwable? = null
    }

    private fun TestScope.rig(repo: FakeRepository = FakeRepository()): Rig {
        val picks = Picks()
        val logged = mutableListOf<String>()
        lateinit var rig: Rig
        val downloads = OfflineDownloads({ rig.openFailure?.let { throw it }; repo }, backgroundScope, picks, log = { logged += it })
        val ended = mutableListOf<Unit>()
        rig = Rig(repo, picks, downloads, ended, logged)
        backgroundScope.launch { downloads.ended.collect { ended += it } }
        runCurrent()
        return rig
    }

    /** Android's read failure (`AvailabilityOfflineMaps.kt:149-150`): logged in its words, and its line said. */
    private fun Rig.assertTheReadFailureIsLoggedAndSaid() {
        assertTrue(logged.any { it.startsWith("Couldn't read offline regions.") }, "not logged in Android's words: $logged")
        assertEquals("Couldn't read offline regions.", downloads.readError.value, "Android's read-failure line is not said")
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

    /** RECORD -404: the tiles of areas kept on disk unlisted count against the budget at Download (the shared rule). */
    @Test
    fun theTilesOfAreasKeptOnDiskUnlistedPushADownloadOverTheBudget() = runTest {
        val r = rig()
        val estimate = estimateServedOfflineTileCount(area)
        r.repo.kept = OfflineMapRepository.TILE_COUNT_LIMIT - estimate + 1
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals(PickerStatus.Failed(budgetRefusal(estimate, estimate - 1L)), r.downloads.status.value)
        assertEquals(OfflineDownloadDecision.OverBudget(estimate, estimate - 1L), r.downloads.lastDecision)
        assertTrue(r.repo.downloads.isEmpty(), "a download was asked for over the budget")
        assertTrue(r.ended.isEmpty())
    }

    /** One tile fewer kept: the area fits exactly and downloads (Allowed, the shared rule's edge). */
    @Test
    fun anAreaFillingExactlyWhatTheKeptAreasLeaveDownloads() = runTest {
        val r = rig()
        val estimate = estimateServedOfflineTileCount(area)
        r.repo.kept = OfflineMapRepository.TILE_COUNT_LIMIT - estimate
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals(OfflineDownloadDecision.Allowed, r.downloads.lastDecision)
        assertEquals(1, r.repo.downloads.size)
    }

    /**
     * A second download asked for while one runs: refused by the shared rule (DownloadRunning) with no words of its own,
     * the status unchanged, logged in Android's words, nothing more asked of the repository.
     */
    @Test
    fun aSecondDownloadWhileOneRunsIsRefusedByTheSharedRuleWithNoWords() = runTest {
        val r = rig()
        assertTrue(r.downloads.start("", area))
        runCurrent()
        val reads = r.repo.listReads
        assertFalse(r.downloads.start("Other", area))
        runCurrent()
        assertEquals(OfflineDownloadDecision.DownloadRunning, r.downloads.lastDecision)
        assertEquals(PickerStatus.Downloading(0, 0), r.downloads.status.value, "the running download's status changed")
        assertEquals(1, r.repo.downloads.size)
        assertEquals(reads, r.repo.listReads, "the store was read for a refused download")
        assertTrue(r.logged.any { it == "A download was asked for while one is running; refused." }, "not logged: ${r.logged}")
    }

    /** A failed read at Download is the shared rule's ListUnreadable, refused in the merged words (RECORD -404). */
    @Test
    fun aFailedReadAtDownloadIsTheSharedRulesListUnreadable() = runTest {
        val r = rig()
        r.repo.listFailure = IOException("Couldn't read the offline areas.")
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals(OfflineDownloadDecision.ListUnreadable, r.downloads.lastDecision)
        assertEquals(PickerStatus.Failed("Couldn't read offline regions."), r.downloads.status.value)
        assertTrue(r.repo.downloads.isEmpty())
        assertTrue(r.ended.isEmpty())
    }

    /** The picker's figure (its estimate line) subtracts the kept areas' tiles: the shared remainingOfflineTileBudget. */
    @Test
    fun thePickersRemainingBudgetSubtractsTheAreasKeptOnDiskUnlisted() = runTest {
        val r = rig()
        r.repo.listed += summary(1, "One", area)
        r.repo.kept = 2_000L
        r.downloads.refresh()
        assertEquals(remainingOfflineTileBudget(r.repo.listed, 2_000L), r.downloads.remainingBudget())
        assertEquals(OfflineMapRepository.TILE_COUNT_LIMIT - r.repo.listed.budgetTilesUsed() - 2_000L, r.downloads.remainingBudget())
        r.repo.listFailure = IOException("Couldn't read the offline areas.")
        r.downloads.refresh()
        assertEquals(remainingOfflineTileBudget(r.repo.listed, 2_000L), r.downloads.remainingBudget(), "a failed read changed the figure")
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

    /**
     * The owner, 2026-12-21 ("Option 1"): a store that cannot open at Download is a read that failed at that moment: the
     * download is refused in Android's read-failure words, logged, and nothing is asked of the repository. Not a download's
     * end (no download began), as the budget's refusal. Was "Couldn't download offline maps." and one end.
     */
    @Test
    fun aStoreThatCannotOpenAtDownloadIsRefusedInTheReadWords() = runTest {
        val r = rig()
        r.openFailure = IOException("Couldn't open the database.")
        r.downloads.start("", area)
        runCurrent()
        assertEquals(PickerStatus.Failed("Couldn't read offline regions."), r.downloads.status.value)
        assertTrue(r.repo.downloads.isEmpty(), "a download was asked for")
        assertTrue(r.ended.isEmpty(), "a refusal is not a download's end")
        r.assertTheReadFailureIsLoggedAndSaid()
    }

    /** A store that cannot open when the picker opens: logged and said as Android's, the areas last read kept. */
    @Test
    fun anOpenThatFailsAtTheOpeningIsLoggedAndSaidAndTheListIsKept() = runTest {
        val r = rig()
        r.repo.listed += summary(1, "One", area)
        r.downloads.refresh()
        assertEquals(1, r.downloads.areas.value.size)
        assertNull(r.downloads.readError.value)
        r.openFailure = IOException("Couldn't open the database.")
        r.downloads.refresh()
        r.assertTheReadFailureIsLoggedAndSaid()
        assertEquals(1, r.downloads.areas.value.size, "the areas last read were not kept")
    }

    /** A listing that fails when the picker opens: logged and said, the areas last read kept; a good read clears the line. */
    @Test
    fun aListingThatFailsAtTheOpeningIsLoggedAndSaidAndTheListIsKept() = runTest {
        val r = rig()
        r.repo.listed += summary(1, "One", area)
        r.downloads.refresh()
        r.repo.listFailure = IOException("Couldn't read the offline areas.")
        r.downloads.refresh()
        r.assertTheReadFailureIsLoggedAndSaid()
        assertEquals(1, r.downloads.areas.value.size, "the areas last read were not kept")
        r.repo.listFailure = null
        r.downloads.refresh()
        assertNull(r.downloads.readError.value, "a good read did not clear the read failure")
    }

    /**
     * The budget spent at the opening's read, then the listing fails at Download: refused in the read-failure words (not
     * checked against the list held), and no download asked of the repository.
     */
    @Test
    fun aListingThatFailsAtDownloadWithTheBudgetSpentIsRefusedAndNothingIsAsked() = runTest {
        val r = rig()
        r.repo.listed += (1L..3L).map { summary(it, "Big $it", Region(0.0, 0.0, OfflineMapRepository.MAX_RADIUS_KM)) }
        r.downloads.refresh()
        r.repo.listFailure = IOException("Couldn't read the offline areas.")
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals(PickerStatus.Failed("Couldn't read offline regions."), r.downloads.status.value)
        assertTrue(r.repo.downloads.isEmpty(), "a download was asked for")
        assertTrue(r.ended.isEmpty(), "a refusal is not a download's end")
        r.assertTheReadFailureIsLoggedAndSaid()
    }

    /** A good first read with room left, then the listing fails at Download: still refused (the owner: never passed by any means). */
    @Test
    fun aListingThatFailsAtDownloadAfterAGoodReadWithRoomLeftIsStillRefused() = runTest {
        val r = rig()
        r.downloads.refresh()
        assertEquals(0L, r.downloads.areas.value.budgetTilesUsed())
        r.repo.listFailure = IOException("Couldn't read the offline areas.")
        assertTrue(r.downloads.start("", area))
        runCurrent()
        assertEquals(PickerStatus.Failed("Couldn't read offline regions."), r.downloads.status.value)
        assertTrue(r.repo.downloads.isEmpty(), "a download was asked for on a failed read")
        assertTrue(r.ended.isEmpty())
        r.assertTheReadFailureIsLoggedAndSaid()
    }

    /**
     * A listing that lands late: the areas (the estimate line's budget) change when it lands, not before; and a read asked
     * earlier that lands after a later one never puts its older list back.
     */
    @Test
    fun aListingReadLateUpdatesTheAreasWhenItLandsAndNeverOverANewerOne() = runTest {
        val r = rig()
        r.repo.listed += summary(1, "One", area)
        val first = CompletableDeferred<Unit>()
        r.repo.listGates += first
        backgroundScope.launch { r.downloads.refresh() }
        runCurrent()
        assertTrue(r.downloads.areas.value.isEmpty(), "the areas changed before the read landed")
        first.complete(Unit)
        runCurrent()
        assertEquals(listOf(1L), r.downloads.areas.value.map { it.id }, "the late read did not update the areas")
        val older = CompletableDeferred<Unit>()
        r.repo.listGates += older
        backgroundScope.launch { r.downloads.refresh() }
        runCurrent()
        r.repo.listed += summary(2, "Two", area)
        r.downloads.refresh()
        assertEquals(listOf(1L, 2L), r.downloads.areas.value.map { it.id })
        older.complete(Unit)
        runCurrent()
        assertEquals(listOf(1L, 2L), r.downloads.areas.value.map { it.id }, "an older read landing late put its list back")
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
