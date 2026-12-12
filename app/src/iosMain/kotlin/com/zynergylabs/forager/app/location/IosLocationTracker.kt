package com.zynergylabs.forager.app.location

import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.LocationTracker
import com.zynergylabs.forager.app.domain.coreLocationFixTreatment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transform

/**
 * The shared [LocationTracker] on iOS (dispatch 2026-12-03-location-adapter-ios; RECORD -281, -282): [CoreLocationWrapper]'s
 * readings through the shared rule [coreLocationFixTreatment] (Forager RECORD -2258), and nothing else decides a provider.
 *
 * - **A reading** becomes one [LocationFix.Update]. Its horizontal accuracy is converted to `Float` **once**; that one
 *   `Float` is what the rule judges and what the update carries, so the two can never disagree (Forager's review of D,
 *   should-fix S3: a Core Location `Double` just above 20 m converts to `20f`, which passes). The rule's provider
 *   (`CORE_LOCATION` or `CORE_LOCATION_COARSE`) and its timestamp (rounded down to the second when passing, milliseconds
 *   kept when not) are used as given. Altitude, speed and speed accuracy are the reading's, `null` where Core Location
 *   marked them invalid.
 * - **A reading the rule refuses** (NaN accuracy; the wrapper already drops a negative one): no update, and a log line.
 * - **[CoreLocationEvent.Denied]** becomes one [LocationFix.PermissionDenied]; the wrapper then completes, and so does
 *   this flow: the interface's contract.
 * - **[CoreLocationEvent.Failed]** (any Core Location error other than location-unknown and denied): logged, nothing
 *   emitted, the flow stays open. The interface has no error value, Android's tracker ignores its providers' status
 *   callbacks the same way, and Core Location keeps delivering after such errors; ending the flow would end a recording
 *   on a transient error, and inventing a fix or a denial would be a fabricated value.
 */
class IosLocationTracker internal constructor(
    private val events: Flow<CoreLocationEvent>,
) : LocationTracker {
    constructor() : this(CoreLocationWrapper().events)

    override val fixes: Flow<LocationFix> = events.transform { event ->
        when (event) {
            is CoreLocationEvent.Fix -> event.fix.toUpdate()?.let { emit(it) }
            is CoreLocationEvent.Denied -> emit(LocationFix.PermissionDenied)
            is CoreLocationEvent.Failed ->
                log("Core Location error ${event.domain} ${event.code} (${event.description}): logged, no fix, still collecting")
        }
    }

    internal companion object {
        fun log(line: String) = println("IosLocationTracker: $line")

        /** The one place a reading becomes an update; `null` when the shared rule refuses it. */
        fun CoreLocationReading.toUpdate(): LocationFix.Update? {
            val accuracy: Float = horizontalAccuracyMeters.toFloat()
            val treatment = coreLocationFixTreatment(accuracy, timestampEpochMillis)
            if (treatment == null) {
                log("dropped a reading the rule refuses: accuracy $accuracy at $timestampEpochMillis")
                return null
            }
            // The geoid's depth here, for showing a sea-level height (IosSeaLevel); the update keeps the ellipsoid height.
            IosSeaLevel.record(this)
            return LocationFix.Update(
                lat = lat,
                lng = lng,
                altitude = altitudeMeters,
                accuracyMeters = accuracy,
                timestampEpochMillis = treatment.timestampEpochMillis,
                provider = treatment.provider,
                speedMetersPerSecond = speedMetersPerSecond?.toFloat(),
                speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond?.toFloat(),
            )
        }
    }
}
