package com.zynergylabs.forager.app.sensor

import platform.CoreMotion.CMAltimeter
import platform.CoreMotion.CMAuthorizationStatusAuthorized
import platform.CoreMotion.CMAuthorizationStatusDenied
import platform.CoreMotion.CMAuthorizationStatusNotDetermined
import platform.CoreMotion.CMAuthorizationStatusRestricted
import platform.Foundation.NSBundle
import platform.Foundation.NSOperationQueue

/** The Motion & Fitness permission as Core Motion reports it (`CMAuthorizationStatus`). */
enum class MotionAuthorization { NotDetermined, Restricted, Denied, Authorized }

/**
 * The altimeter as this project owns it (report `docs/audits/2026-12-05-barometer-ios.md`, section 3): tests pass a fake,
 * the app [CoreMotionAltimeter]. [start] delivers each reading's pressure in kPa and its timestamp in seconds since boot,
 * or an error's code; [stop] ends delivery.
 */
interface AltimeterSource {
    val available: Boolean

    /** Whether the app's Info.plist carries `NSMotionUsageDescription`, without which starting updates crashes the app. */
    val usageDescribed: Boolean
    val authorization: MotionAuthorization
    fun start(onReading: (kPa: Double, timestampSeconds: Double) -> Unit, onError: (code: Long) -> Unit)
    fun stop()
}

/**
 * Core Motion's `CMAltimeter`, relative altitude updates, read for their `pressure` (kPa) and `timestamp` (seconds since
 * boot); the relative altitude itself is not used (report, section 2). The only file that names Core Motion. Starting
 * updates without `NSMotionUsageDescription` in the app's Info.plist crashes the app (Apple), so [usageDescribed] reads
 * the key first ([motionUsageDescribed]) and the provider starts nothing without it.
 */
class CoreMotionAltimeter : AltimeterSource {
    private val altimeter = CMAltimeter()
    private val queue = NSOperationQueue().apply { maxConcurrentOperationCount = 1 }

    override val available: Boolean get() = CMAltimeter.isRelativeAltitudeAvailable()

    override val usageDescribed: Boolean
        get() = motionUsageDescribed { NSBundle.mainBundle.objectForInfoDictionaryKey(it) }

    override val authorization: MotionAuthorization
        get() = when (val status = CMAltimeter.authorizationStatus()) {
            CMAuthorizationStatusAuthorized -> MotionAuthorization.Authorized
            CMAuthorizationStatusDenied -> MotionAuthorization.Denied
            CMAuthorizationStatusRestricted -> MotionAuthorization.Restricted
            CMAuthorizationStatusNotDetermined -> MotionAuthorization.NotDetermined
            else -> error("unknown CMAuthorizationStatus $status")
        }

    override fun start(onReading: (kPa: Double, timestampSeconds: Double) -> Unit, onError: (code: Long) -> Unit) {
        altimeter.startRelativeAltitudeUpdatesToQueue(queue) { data, error ->
            when {
                error != null -> onError(error.code)
                data != null -> onReading(data.pressure.doubleValue, data.timestamp)
                else -> onError(NO_DATA_NO_ERROR)
            }
        }
    }

    override fun stop() = altimeter.stopRelativeAltitudeUpdates()

    private companion object {
        /** Not a Core Motion code: a handler call with neither data nor an error, which Apple's handler type does not expect. */
        const val NO_DATA_NO_ERROR = -1L
    }
}

/**
 * Whether the Info dictionary read by [infoValue] describes motion use: `NSMotionUsageDescription` (Apple's key) holds a
 * string that is not blank. An empty or blank value counts as missing: what Core Motion does with one cannot be seen on a
 * simulator, so it takes the no-barometer path rather than risk the crash a missing string causes (report, section 9).
 */
internal fun motionUsageDescribed(infoValue: (String) -> Any?): Boolean =
    (infoValue(MOTION_USAGE_DESCRIPTION_KEY) as? String)?.isNotBlank() == true

private const val MOTION_USAGE_DESCRIPTION_KEY = "NSMotionUsageDescription"
