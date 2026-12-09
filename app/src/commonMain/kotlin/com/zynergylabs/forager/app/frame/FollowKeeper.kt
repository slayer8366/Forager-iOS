package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex

/** How many recentres one fix (or one Locate) may issue to a camera that keeps resting off the dot. */
const val FOLLOW_RECENTRE_ATTEMPTS = 2

/** How far off the dot, in pt, a resting camera may be and still count as on it. */
const val FOLLOW_ON_DOT_TOLERANCE_PT = 2f

/** What [FollowKeeper] needs of the map's camera. */
interface FollowCamera {
    /** The dot's distance from the camera's centre on screen, in pt; null when there is no dot or no map to measure. */
    fun dotOffCentrePt(): Float?

    /** Whether the first position's zoom has yet to land (an animation carrying it was cancelled, or none has run). */
    fun firstZoomOwed(): Boolean

    /** Animates the camera to the dot (with the first position's zoom while owed); throws [CancellationException] when the map cancels it. */
    suspend fun recentre()

    /** Returns once the camera is still. */
    suspend fun awaitStill()
}

/**
 * Android's following is a mode the map holds, not one move (`CameraMode.TRACKING`, Android's `MapLocationDot.kt:90`):
 * while it is on, the camera stays on the dot, and only a gesture breaks it (`LiveLocationPuck.kt:150`). Here a follow is
 * one animation, which the map can cancel (maplibre-compose's `animateCamera`: "accepted input, full camera assignment, or
 * attachment loss cancels the call"). [settle] brings a camera at rest back to the dot: it recentres, waits for the camera to
 * be still, and checks the result, up to [FOLLOW_RECENTRE_ATTEMPTS] times per fix ([fixArrived]); on the dot with no zoom
 * owed, or with follow off, it does nothing. One settle at a time.
 */
class FollowKeeper {
    private var attempts = 0
    private val busy = Mutex()

    /** A new fix or a Locate: the bound starts again. */
    fun fixArrived() {
        attempts = 0
    }

    /** Returns how many recentres it issued. */
    suspend fun settle(following: () -> Boolean, camera: FollowCamera): Int {
        if (!busy.tryLock()) return 0
        var issued = 0
        try {
            while (following()) {
                val off = camera.dotOffCentrePt() ?: break
                if (off <= FOLLOW_ON_DOT_TOLERANCE_PT && !camera.firstZoomOwed()) break
                if (attempts >= FOLLOW_RECENTRE_ATTEMPTS) break
                attempts++
                issued++
                try {
                    camera.recentre()
                } catch (e: CancellationException) {
                    // The map cancelled it; checked again below. A cancellation of the caller itself goes on.
                    currentCoroutineContext().ensureActive()
                }
                camera.awaitStill()
            }
        } finally {
            busy.unlock()
        }
        return issued
    }
}

/**
 * The follow's wiring, one place for both rules, fed every change of the camera's motion in order: a gesture ends follow
 * (MapLibre's TRACKING dismissal on Android) before the rest that follows it is handled; every rest is settled; a new fix
 * or Locate is [follow].
 */
class FollowWiring(
    private val following: () -> Boolean,
    private val setFollowing: (Boolean) -> Unit,
    private val camera: FollowCamera,
    private val keeper: FollowKeeper = FollowKeeper(),
) {
    suspend fun onCameraMove(moving: Boolean, byGesture: Boolean) {
        if (moving && byGesture && following()) setFollowing(false)
        if (!moving) keeper.settle(following, camera)
    }

    /** A new fix while following, or Locate: the bound starts again and the camera is brought to the dot. */
    suspend fun follow() {
        keeper.fixArrived()
        keeper.settle(following, camera)
    }
}
