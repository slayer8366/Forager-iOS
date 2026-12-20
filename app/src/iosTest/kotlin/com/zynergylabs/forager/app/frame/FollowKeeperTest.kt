package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * While following, the camera ends on the dot (Android's `CameraMode.TRACKING`, `MapLocationDot.kt:90`: a mode the SDK
 * holds, which only a gesture breaks, `LiveLocationPuck.kt:150`). A recentre the map cancels is issued again, at most
 * [FOLLOW_RECENTRE_ATTEMPTS] times per fix, its own result checked each time; the first position's zoom is carried until an
 * animation lands; a gesture turns follow off before the rest that follows it is handled; on the dot, no call.
 */
class FollowKeeperTest {
    /** A camera [offPt] off the dot; each recentre is cancelled while [cancelNext] is above 0, without moving it. */
    private class FakeCamera(var offPt: Float?, var cancelNext: Int = 0, var zoomOwed: Boolean = false) : FollowCamera {
        var recentres = 0
        val zoomsSent = mutableListOf<Boolean>()
        override fun dotOffCentrePt(): Float? = offPt
        override fun firstZoomOwed(): Boolean = zoomOwed
        override suspend fun recentre() {
            recentres++
            zoomsSent += zoomOwed
            if (cancelNext > 0) {
                cancelNext--
                throw CancellationException("cancelled by another camera command")
            }
            offPt = 0f
            zoomOwed = false
        }
        override suspend fun awaitStill() = Unit
    }

    private class Flag(var on: Boolean = true)

    private fun wiring(camera: FakeCamera, flag: Flag) = FollowWiring({ flag.on }, { flag.on = it }, camera)

    @Test
    fun aCancelledLocateIsIssuedAgainAndTheCameraEndsOnTheDot() = runTest {
        val camera = FakeCamera(offPt = 120f, cancelNext = 1)
        val flag = Flag()
        wiring(camera, flag).follow()
        assertEquals(2, camera.recentres, "the cancelled recentre was not issued again")
        assertEquals(0f, camera.offPt, "the camera did not end on the dot")
        assertTrue(flag.on)
    }

    @Test
    fun aKeeperRecentreCancelledWithoutMovingIsCheckedAndIssuedAgain() = runTest {
        // No camera move follows a cancel here, so no rest is reported: the keeper checks its own result.
        val camera = FakeCamera(offPt = 80f, cancelNext = 1)
        val flag = Flag()
        wiring(camera, flag).onCameraMove(moving = false, byGesture = false)
        assertEquals(2, camera.recentres)
        assertEquals(0f, camera.offPt, "the keeper's own cancelled recentre was not checked")
    }

    @Test
    fun theFirstPositionsZoomIsCarriedUntilAnAnimationLands() = runTest {
        val camera = FakeCamera(offPt = 0f, cancelNext = 1, zoomOwed = true)
        wiring(camera, Flag()).follow()
        assertEquals(listOf(true, true), camera.zoomsSent, "the retry dropped the first position's zoom")
        assertFalse(camera.zoomOwed)
    }

    @Test
    fun aGestureTurnsFollowOffBeforeItsRestIsHandledAndNothingRecentres() = runTest {
        val camera = FakeCamera(offPt = 80f)
        val flag = Flag()
        val w = wiring(camera, flag)
        w.onCameraMove(moving = true, byGesture = true)
        assertFalse(flag.on, "a gesture left follow on")
        w.onCameraMove(moving = false, byGesture = false)
        assertEquals(0, camera.recentres, "a recentre after a gesture turned follow off")
        w.onCameraMove(moving = true, byGesture = false)
        assertFalse(flag.on)
    }

    @Test
    fun aProgrammaticMoveLeavesFollowOn() = runTest {
        val flag = Flag()
        wiring(FakeCamera(offPt = 0f), flag).onCameraMove(moving = true, byGesture = false)
        assertTrue(flag.on, "a programmatic move turned follow off")
    }

    @Test
    fun alreadyOnTheDotNothingIsCalled() = runTest {
        val camera = FakeCamera(offPt = 1f)
        wiring(camera, Flag()).onCameraMove(moving = false, byGesture = false)
        camera.offPt = null
        wiring(camera, Flag()).onCameraMove(moving = false, byGesture = false)
        assertEquals(0, camera.recentres)
    }

    @Test
    fun aRecentreCancelledEveryTimeStopsAtItsBoundPerFix() = runTest {
        val camera = FakeCamera(offPt = 60f, cancelNext = Int.MAX_VALUE)
        val w = wiring(camera, Flag())
        repeat(5) { w.onCameraMove(moving = false, byGesture = false) }
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS, camera.recentres, "the recentres were not bounded")
        w.follow()
        assertEquals(2 * FOLLOW_RECENTRE_ATTEMPTS, camera.recentres, "a new fix did not get its own bound")
    }

    /**
     * The review's S3: a pan while a settle runs. The camera's recentre waits on the map, as a real one does; the gesture comes
     * through its own path ([FollowWiring.onGesture]) while the settle is suspended, the map cancels the animation, the camera
     * comes to rest: follow is off and no second recentre snaps the map back from under the finger.
     */
    @Test
    fun aPanDuringASettleTurnsFollowOffAndNothingRecentresAgain() = runTest {
        val flag = Flag()
        val animating = kotlinx.coroutines.CompletableDeferred<Unit>()
        val still = kotlinx.coroutines.CompletableDeferred<Unit>()
        var recentres = 0
        val camera = object : FollowCamera {
            override fun dotOffCentrePt(): Float = 90f
            override fun firstZoomOwed() = false
            override suspend fun recentre() {
                recentres++
                animating.await()
            }
            override suspend fun awaitStill() = still.await()
        }
        val w = FollowWiring({ flag.on }, { flag.on = it }, camera)
        val settling = launch { w.onCameraStill() }
        testScheduler.runCurrent()
        assertEquals(1, recentres)
        w.onGesture(movingByGesture = true)
        assertFalse(flag.on, "the pan left follow on")
        animating.completeExceptionally(CancellationException("the pan cancelled the animation"))
        still.complete(Unit)
        settling.join()
        assertEquals(1, recentres, "a recentre was issued after the pan")
    }

    /** The review's S3: a camera that never comes to rest (a detached map) does not hold the settle, or its lock, forever. */
    @Test
    fun aCameraThatNeverRestsDoesNotHoldTheSettle() = runTest {
        val camera = object : FollowCamera {
            var recentres = 0
            override fun dotOffCentrePt(): Float = 90f
            override fun firstZoomOwed() = false
            override suspend fun recentre() { recentres++ }
            override suspend fun awaitStill() = kotlinx.coroutines.awaitCancellation()
        }
        val w = FollowWiring({ true }, {}, camera)
        w.onCameraStill()
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS, camera.recentres, "the settle did not go on after the bounded wait")
        w.follow()
        assertEquals(2 * FOLLOW_RECENTRE_ATTEMPTS, camera.recentres, "the settle's lock was still held")
    }

    // The first-zoom race (app 50648100588: "fix@913,exit:noMeasure@913" and nothing after, 47 s and a Locate later). Android
    // holds the follow as a mode set once the style has loaded (MapStyleReload.kt:198-209, activateLiveLocationIfPermitted with
    // CameraMode.TRACKING, LiveLocationPuck.kt:193-196), so a fix before the map is ready is never dropped; and its Locate sets
    // TRACKING again whether or not it was on (MapLocationDot.kt:90). Forager pre-main 970abaac5.

    /** A camera that cannot measure until [ready] completes, or, with [never], never within its wait. */
    private class LateMeasureCamera(var offPt: Float, private val never: Boolean = false) : FollowCamera {
        var measurable = false
        var zoomOwed = true
        var recentres = 0
        var waits = 0
        val ready = CompletableDeferred<Unit>()
        override fun dotOffCentrePt(): Float? = if (measurable) offPt else null
        override fun firstZoomOwed(): Boolean = zoomOwed
        override suspend fun recentre() {
            recentres++
            offPt = 0f
            zoomOwed = false
        }
        override suspend fun awaitStill() = Unit
        override suspend fun awaitMeasurable(): Boolean {
            waits++
            if (never) return false
            ready.await()
            measurable = true
            return true
        }
    }

    @Test
    fun aFixWhileTheMapCannotMeasureIsSettledOnceItCanWithNoNewFix() = runTest {
        val camera = LateMeasureCamera(offPt = 120f)
        val keeper = FollowKeeper()
        val w = FollowWiring({ true }, {}, camera, keeper)
        val settling = launch { w.follow() }
        testScheduler.runCurrent()
        assertEquals(0, camera.recentres, "a recentre before the map could measure")
        camera.ready.complete(Unit)
        settling.join()
        assertEquals(1, camera.recentres, "not settled once the map could measure")
        assertEquals(0f, camera.offPt, "the camera did not end on the dot")
        assertFalse(camera.zoomOwed, "the first zoom is still owed")
        assertFalse(keeper.measureOwed)
    }

    @Test
    fun aMapThatNeverMeasuresGetsNoRecentreStaysOwedAndDoesNotSpin() = runTest {
        val camera = LateMeasureCamera(offPt = 120f, never = true)
        val keeper = FollowKeeper()
        val w = FollowWiring({ true }, {}, camera, keeper)
        w.follow()
        assertEquals(0, camera.recentres)
        assertTrue(camera.zoomOwed, "the first zoom no longer owed")
        assertTrue(keeper.measureOwed, "the fix was dropped, not kept owed")
        assertEquals(1, camera.waits, "the keeper waited more than once for one settle")
        // Later the map can measure, with no new fix: the next settle (a rest of the camera) pays it.
        camera.measurable = true
        w.onCameraStill()
        assertEquals(1, camera.recentres, "the owed fix was not settled at the next rest")
        assertFalse(keeper.measureOwed)
    }

    @Test
    fun locateWithFollowOnRecentresEvenWithTheAttemptsSpent() = runTest {
        val camera = FakeCamera(offPt = 120f, cancelNext = FOLLOW_RECENTRE_ATTEMPTS)
        val w = wiring(camera, Flag())
        w.follow()
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS, camera.recentres)
        w.onCameraStill()
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS, camera.recentres, "the attempts were not spent")
        w.locate()
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS + 1, camera.recentres, "Locate with follow on did not recentre")
        assertEquals(0f, camera.offPt)
    }

    /**
     * No dot, nothing owed (app 50652682886: settles with no fix yet left "exit:noMeasure" and set the debt, so every map event
     * then ran a settle, a dozen "busy" in 2 s while the first fix's settle waited for the map).
     */
    @Test
    fun withNoDotNothingIsOwed() = runTest {
        val camera = object : FollowCamera {
            var waits = 0
            override fun dotOffCentrePt(): Float? = null
            override fun firstZoomOwed() = true
            override suspend fun recentre() = Unit
            override suspend fun awaitStill() = Unit
            override suspend fun awaitMeasurable(): Boolean { waits++; return false }
            override fun hasDot(): Boolean = false
        }
        val keeper = FollowKeeper()
        FollowWiring({ true }, {}, camera, keeper).onCameraStill()
        assertFalse(keeper.measureOwed, "a settle with no dot left a debt")
    }

    /** The frame's Locate asks again even while following (the effect that runs Locate is keyed on the count). */
    @Test
    fun aLocateWhileFollowingIsStillARequest() {
        val state = MapScreenState(MemoryClusterPlacementStore(), { 0L }, 0L)
        state.isFollowing = true
        val before = state.locateRequests
        state.requestLocate()
        assertTrue(state.isFollowing)
        assertEquals(before + 1, state.locateRequests, "a Locate while following was not a new request")
    }
}
