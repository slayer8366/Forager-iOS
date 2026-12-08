package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** How many times one follow re-centres a camera that keeps coming to rest off the dot before it leaves it. */
const val FOLLOW_RECENTRE_ATTEMPTS = 2

/** How far off the dot, in pt, a resting camera may be and still count as on it. */
const val FOLLOW_ON_DOT_TOLERANCE_PT = 2f

/** What [FollowKeeper] needs of the map's camera. */
interface FollowCamera {
    /** The dot's distance from the camera's centre on screen, in pt; null when there is no dot or no map to measure. */
    fun dotOffCentrePt(): Float?

    /** Whether a gesture holds the camera now. */
    val gestureActive: Boolean

    /** Animates the camera's centre to the dot; throws [CancellationException] when the map cancels the animation. */
    suspend fun recentre()
}

/**
 * Android's following is a mode the map holds, not one move (`CameraMode.TRACKING`, Android's `MapLocationDot.kt:90`):
 * while it is on, the camera stays on the dot, and only a gesture breaks it (`LiveLocationPuck.kt:150`, MapLibre's own
 * gesture detection). Here following starts with one animation, which the map can cancel (maplibre-compose's
 * `animateCamera`: "accepted input, full camera assignment, or attachment loss cancels the call"); left alone that leaves
 * follow on with the camera off the dot until the next fix. So when the camera comes to rest while following and off the
 * dot, the keeper re-centres, at most [FOLLOW_RECENTRE_ATTEMPTS] times per follow; on the dot, or under a gesture, nothing.
 */
class FollowKeeper {
    private var attempts = 0

    /** A follow began (Locate, the first fix) or a new fix arrived: the bound starts again. */
    fun followStarted() {
        attempts = 0
    }

    /** The camera came to rest. Returns whether a re-centre was issued. */
    suspend fun onCameraIdle(following: Boolean, camera: FollowCamera): Boolean {
        if (!following || camera.gestureActive) return false
        val off = camera.dotOffCentrePt() ?: return false
        if (off <= FOLLOW_ON_DOT_TOLERANCE_PT) {
            attempts = 0
            return false
        }
        if (attempts >= FOLLOW_RECENTRE_ATTEMPTS) return false
        attempts++
        try {
            camera.recentre()
        } catch (e: CancellationException) {
            // The map cancelled this animation too; the next rest decides. A cancellation of the caller itself goes on.
            currentCoroutineContext().ensureActive()
        }
        return true
    }
}

/** The follow flag after a camera move: a gesture ends following (MapLibre's TRACKING dismissal on Android); nothing else does. */
fun followAfterCameraMove(following: Boolean, movingByGesture: Boolean): Boolean = following && !movingByGesture
