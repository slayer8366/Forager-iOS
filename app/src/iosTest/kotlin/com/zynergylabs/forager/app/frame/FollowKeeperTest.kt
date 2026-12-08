package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * While following, the camera ends on the dot (Android's `CameraMode.TRACKING`, `MapLocationDot.kt:90`: a mode the SDK
 * holds, which only a gesture breaks, `LiveLocationPuck.kt:150`). A recentre whose animation was cancelled is issued again
 * when the camera comes to rest off the dot, a bounded number of times; a gesture turns follow off and nothing recentres;
 * a camera already on the dot gets no call.
 */
class FollowKeeperTest {
    /** A camera whose dot is [offPt] from its centre; each recentre is cancelled while [cancelNext] is above 0. */
    private class FakeCamera(var offPt: Float?, var cancelNext: Int = 0, override var gestureActive: Boolean = false) : FollowCamera {
        var recentres = 0
        override fun dotOffCentrePt(): Float? = offPt
        override suspend fun recentre() {
            recentres++
            if (cancelNext > 0) {
                cancelNext--
                throw CancellationException("the animation was cancelled by another camera command")
            }
            offPt = 0f
        }
    }

    @Test
    fun aCancelledRecentreIsIssuedAgainWhenTheCameraRestsAndEndsOnTheDot() = runTest {
        val camera = FakeCamera(offPt = 120f, cancelNext = 1)
        val keeper = FollowKeeper()
        // Locate's own animation, cancelled: the camera rests 120 pt off the dot, follow still on.
        runCatching { camera.recentre() }
        assertEquals(1, camera.recentres)
        assertTrue(keeper.onCameraIdle(following = true, camera), "no second recentre when the camera came to rest off the dot")
        assertEquals(2, camera.recentres)
        assertEquals(0f, camera.offPt, "the camera did not end on the dot")
        assertFalse(keeper.onCameraIdle(following = true, camera), "a recentre with the camera already on the dot")
        assertEquals(2, camera.recentres)
    }

    @Test
    fun aGestureTurnsFollowOffAndNothingRecentres() = runTest {
        val camera = FakeCamera(offPt = 80f, gestureActive = true)
        val keeper = FollowKeeper()
        val following = followAfterCameraMove(following = true, movingByGesture = true)
        assertFalse(following, "a gesture left follow on")
        assertFalse(keeper.onCameraIdle(following, camera))
        camera.gestureActive = false
        assertFalse(keeper.onCameraIdle(following, camera), "a recentre after a gesture turned follow off")
        assertEquals(0, camera.recentres)
        assertTrue(followAfterCameraMove(following = true, movingByGesture = false), "a programmatic move turned follow off")
    }

    @Test
    fun alreadyOnTheDotNothingIsCalled() = runTest {
        val camera = FakeCamera(offPt = 1f)
        assertFalse(FollowKeeper().onCameraIdle(following = true, camera))
        camera.offPt = null
        assertFalse(FollowKeeper().onCameraIdle(following = true, camera), "a recentre with no dot on screen to measure")
        assertEquals(0, camera.recentres)
    }

    @Test
    fun aRecentreCancelledEveryTimeStopsAtItsBoundAndANewFollowStartsAgain() = runTest {
        val camera = FakeCamera(offPt = 60f, cancelNext = Int.MAX_VALUE)
        val keeper = FollowKeeper()
        repeat(10) { keeper.onCameraIdle(following = true, camera) }
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS, camera.recentres, "the recentres were not bounded")
        keeper.followStarted()
        keeper.onCameraIdle(following = true, camera)
        assertEquals(FOLLOW_RECENTRE_ATTEMPTS + 1, camera.recentres, "a new follow (Locate, a new fix) did not try again")
    }
}
