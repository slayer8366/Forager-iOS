package com.zynergylabs.forager.app.frame

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull

/** How many recentres one fix (or one Locate) may issue to a camera that keeps resting off the dot. */
const val FOLLOW_RECENTRE_ATTEMPTS = 2

/** The longest a settle waits for the camera to be still (a detached map, the app in the background, never is). */
const val FOLLOW_STILL_WAIT_MILLIS = 3_000L

/**
 * The longest a settle waits for the map to be able to measure the dot ([FollowCamera.awaitMeasurable]); past it the fix
 * stays owed ([FollowKeeper.measureOwed]) and the next settle pays it.
 */
const val FOLLOW_MEASURE_WAIT_MILLIS = 10_000L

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

    /**
     * Returns true once [dotOffCentrePt] can be measured (the map can project), false if it cannot within its bound or there is
     * no dot. The first-zoom race (app 50648100588): a fix can arrive after the style loaded and before the map projects.
     */
    suspend fun awaitMeasurable(): Boolean = false

    /** Whether there is a dot to bring the camera to: with none, nothing is owed. */
    fun hasDot(): Boolean = true
}

/**
 * Android's following is a mode the map holds, not one move (`CameraMode.TRACKING`, Android's `MapLocationDot.kt:90`):
 * while it is on, the camera stays on the dot, and only a gesture breaks it (`LiveLocationPuck.kt:150`). Here a follow is
 * one animation, which the map can cancel (maplibre-compose's `animateCamera`: "accepted input, full camera assignment, or
 * attachment loss cancels the call"). [settle] brings a camera at rest back to the dot: it recentres, waits for the camera to
 * be still, and checks the result, up to [FOLLOW_RECENTRE_ATTEMPTS] times per fix ([fixArrived]); on the dot with no zoom
 * owed, or with follow off, it does nothing. One settle at a time.
 */
class FollowKeeper(
    /**
     * Each step, for the UI tests' probe only (the first-zoom reading, 2026-12-20; the frame passes one that writes only
     * while probing): "fix", "busy", "recentre<n>:landed|cancelled", and the exit, "exit:followOff|noMeasure|onDot|attempts".
     * It changes nothing the keeper does.
     */
    private val trace: (String) -> Unit = {},
) {
    private var attempts = 0
    private val busy = Mutex()

    /**
     * A fix (or Locate) met a map that could not measure the dot and could not wait for it: owed, and paid by the next settle
     * that can measure. Android never drops it: its follow is a mode set once the style has loaded (MapStyleReload.kt:198-209,
     * LiveLocationPuck.kt:193-196, Forager pre-main 970abaac5), so the camera goes to the fix whenever the map can draw it.
     */
    var measureOwed = false
        private set

    /** A new fix or a Locate: the bound starts again. */
    fun fixArrived() {
        attempts = 0
        trace("fix")
    }

    /** Returns how many recentres it issued. */
    suspend fun settle(following: () -> Boolean, camera: FollowCamera): Int {
        if (!busy.tryLock()) {
            trace("busy")
            return 0
        }
        var issued = 0
        try {
            while (true) {
                if (!following()) {
                    trace("exit:followOff")
                    break
                }
                val off = camera.dotOffCentrePt()
                if (off == null) {
                    // The map cannot measure yet: wait for it (not counted against the attempts); if it still cannot, the fix
                    // stays owed for the next settle, instead of being dropped (the first-zoom race).
                    if (camera.awaitMeasurable()) {
                        trace("measurable")
                        continue
                    }
                    // Owed only for a dot (app 50652682886: with no fix yet, each map event ran a settle for nothing).
                    measureOwed = camera.hasDot()
                    trace("exit:noMeasure")
                    break
                }
                measureOwed = false
                if (off <= FOLLOW_ON_DOT_TOLERANCE_PT && !camera.firstZoomOwed()) {
                    trace("exit:onDot")
                    break
                }
                if (attempts >= FOLLOW_RECENTRE_ATTEMPTS) {
                    trace("exit:attempts")
                    break
                }
                attempts++
                issued++
                try {
                    camera.recentre()
                    trace("recentre$attempts:landed")
                } catch (e: CancellationException) {
                    trace("recentre$attempts:cancelled")
                    // The map cancelled it; checked again below. A cancellation of the caller itself goes on.
                    currentCoroutineContext().ensureActive()
                }
                // Bounded (the review's S3): a map that never comes to rest must not hold the settle, or its lock.
                withTimeoutOrNull(FOLLOW_STILL_WAIT_MILLIS) { camera.awaitStill() }
            }
        } finally {
            busy.unlock()
        }
        return issued
    }
}

/**
 * The follow's wiring. Two paths, so neither waits on the other (the review's S3): [onGesture] is fed every change of "the
 * camera moves by a gesture" and ends follow at once, as MapLibre's TRACKING dismissal does on Android, even while a settle is
 * suspended; [onCameraStill] settles each rest. A settle checks follow before every recentre, so a pan during one stops it.
 */
class FollowWiring(
    private val following: () -> Boolean,
    private val setFollowing: (Boolean) -> Unit,
    private val camera: FollowCamera,
    private val keeper: FollowKeeper = FollowKeeper(),
) {
    fun onGesture(movingByGesture: Boolean) {
        if (movingByGesture && following()) setFollowing(false)
    }

    suspend fun onCameraStill() {
        keeper.settle(following, camera)
    }

    /** Both, in order: the tests' single feed. */
    suspend fun onCameraMove(moving: Boolean, byGesture: Boolean) {
        onGesture(moving && byGesture)
        if (!moving) onCameraStill()
    }

    /** A new fix while following, or Locate: the bound starts again and the camera is brought to the dot. */
    suspend fun follow() {
        keeper.fixArrived()
        keeper.settle(following, camera)
    }

    /**
     * Locate, follow already on or not: as Android's Locate, which sets TRACKING again whether or not it was on
     * (MapLocationDot.kt:90, Forager pre-main 970abaac5), the bound starts again and the camera is brought to the dot.
     */
    suspend fun locate() = follow()

    /** Whether a fix is owed for want of a map that could measure ([FollowKeeper.measureOwed]). */
    val measureOwed: Boolean get() = keeper.measureOwed
}
