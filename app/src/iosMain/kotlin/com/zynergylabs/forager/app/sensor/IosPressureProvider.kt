package com.zynergylabs.forager.app.sensor

import com.zynergylabs.forager.app.domain.ElapsedRealtimeClock
import com.zynergylabs.forager.app.domain.PRESSURE_MAX_AGE_NANOS
import com.zynergylabs.forager.app.domain.PressureProvider
import com.zynergylabs.forager.app.domain.PressureReading
import com.zynergylabs.forager.app.recording.systemUptimeClock
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import platform.Foundation.NSLock

/**
 * The iPhone's barometer as the recording's pressure provider (dispatch 2026-12-05-barometer-ios; RECORD -311, -312; report
 * `docs/audits/2026-12-05-barometer-ios.md`, section 3), in the shape of Android's `AndroidPressureProvider`:
 *
 * - **No altimeter** (the simulator; a device without one): one `null`, then complete, nothing started. Android's path.
 * - **No `NSMotionUsageDescription` in the app's Info.plist:** the same, so the app never starts updates without it, which
 *   Apple says crashes the app. The key waits on the owner's approval of its words (report, section 4); until it is in
 *   `iosApp/project.yml` every recording takes this path, and says so in the log.
 * - **Motion permission denied or restricted:** the same `null`, then complete, nothing started.
 * - **Not yet asked, or authorized:** relative altitude updates start; starting them is what shows the Motion & Fitness
 *   prompt. Each reading becomes a [PressureReading] in hPa (Core Motion's kPa × 10) stamped with the reading's own time
 *   in nanoseconds on the system uptime clock, the holder's [systemUptimeClock].
 * - **An error from Core Motion** (for example the prompt answered "Don't Allow"): updates stop, as Apple advises, the code
 *   is logged, and one `null` then completion, so the session drops its last reading and the walk reads heights from GPS.
 *
 * Core Motion's timestamp is on the uptime clock by an Apple engineer's informal word, not a documented contract (report,
 * section 2). So the first reading of each collection logs its age on [clock], with a warning if the shared freshness rule
 * would drop it: a check printed for the first walk on an iPhone, not a rule; nothing the session does changes.
 */
class IosPressureProvider internal constructor(
    private val sourceFactory: () -> AltimeterSource,
    private val clock: ElapsedRealtimeClock,
    private val log: (String) -> Unit,
) : PressureProvider {

    constructor() : this({ CoreMotionAltimeter() }, systemUptimeClock, { println("IosPressureProvider: $it") })

    override val readings: Flow<PressureReading?> = callbackFlow {
        val source = sourceFactory()
        val unavailableBecause = when {
            !source.available -> "no altimeter on this device"
            !source.usageDescribed -> "no NSMotionUsageDescription in the app's Info.plist"
            else -> when (val authorization = source.authorization) {
                MotionAuthorization.Denied, MotionAuthorization.Restricted -> "motion permission $authorization"
                MotionAuthorization.NotDetermined, MotionAuthorization.Authorized -> null
            }
        }
        if (unavailableBecause != null) {
            log("no pressure: $unavailableBecause")
            trySend(null)
            close()
            return@callbackFlow
        }
        var first = true
        source.start(
            onReading = { kPa, timestampSeconds ->
                val reading = pressureReadingOf(kPa, timestampSeconds)
                if (first) {
                    first = false
                    val ageNanos = clock.nowNanos() - reading.elapsedRealtimeNanos
                    log("first reading's age on the uptime clock: ${ageNanos / 1_000_000} ms")
                    if (ageNanos !in 0..PRESSURE_MAX_AGE_NANOS) {
                        log("WARN the first reading's age is outside 0 to ${PRESSURE_MAX_AGE_NANOS / 1_000_000} ms: pressures will be dropped as stale")
                    }
                }
                trySend(reading)
            },
            onError = { code ->
                log("Core Motion error $code: updates stopped, no pressure from here on")
                source.stop()
                trySend(null)
                close()
            },
        )
        // Held only once start has returned, so a start that throws leaves nothing held (the review's S3).
        hold(source)
        awaitClose {
            source.stop()
            release(source)
        }
    }.conflate()

    internal companion object {
        /**
         * Every live collection's altimeter: a root for Kotlin/Native's garbage collector while it delivers, as G's
         * `CoreLocationWrapper` holds its delegate. Core Motion keeps the handler strongly, so this may be unneeded; kept
         * until a device shows otherwise (report, sections 3 and 9). Guarded: collections may start and end on any thread.
         */
        private val held = mutableSetOf<AltimeterSource>()
        private val lock = NSLock()

        private fun hold(source: AltimeterSource) { lock.lock(); try { held += source } finally { lock.unlock() } }
        private fun release(source: AltimeterSource) { lock.lock(); try { held -= source } finally { lock.unlock() } }

        /** How many collections are held now: for the tests of the hold. */
        internal fun heldCount(): Int { lock.lock(); try { return held.size } finally { lock.unlock() } }
    }
}

/**
 * Core Motion's reading in Android's units: hPa from kPa (× 10), and nanoseconds from seconds since boot by the same
 * arithmetic as [systemUptimeClock], so a reading and the holder's clock read at one instant agree exactly.
 */
internal fun pressureReadingOf(kPa: Double, timestampSeconds: Double): PressureReading =
    PressureReading(hPa = (kPa * 10.0).toFloat(), elapsedRealtimeNanos = (timestampSeconds * 1_000_000_000.0).toLong())
