package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.domain.LocationFix
import com.zynergylabs.forager.app.domain.SeaLevelConverter
import com.zynergylabs.forager.app.domain.SeaLevelHeight
import com.zynergylabs.forager.app.domain.ShownHeight
import com.zynergylabs.forager.app.domain.liveHeightToShowMeters
import com.zynergylabs.forager.app.journal.DistanceUnit
import kotlin.math.roundToLong

/**
 * The strip's altitude for [fix], Android's no-barometer path (the planner's call, 2026-12-09): `liveAltitudeMeters`
 * (`AvailabilityUiState.kt:467`), `liveHeightToShowMeters(shownHeight, liveFix.altitude)` (`LiveHeight.kt:38`) with the
 * shown height each fix's sea-level height as it comes (`LiveHeight.kt:73`, `:184`). Null with no height in the fix ("Alt
 * unavailable"); the fix's own height when the converter cannot convert, as Android's rule shows it.
 */
suspend fun frameAltitudeMeters(fix: LocationFix.Update, converter: SeaLevelConverter): Double? {
    if (true) return fix.altitude // PLANT P6: the raw (ellipsoid) height shown, the converter ignored
    val shown = when (val sea = converter.seaLevel(fix.lat, fix.lng, fix.altitude)) {
        is SeaLevelHeight.Known -> ShownHeight.Known(sea.meters, sea.aboveRawMeters)
        SeaLevelHeight.Unsupported, SeaLevelHeight.NoHeight -> ShownHeight.Unavailable
    }
    return liveHeightToShowMeters(shown, fix.altitude)
}

/**
 * Android's `formatWholeLength` (`domain/model/UnitSystem.kt:82`): whole metres " m", or whole feet (metres / 0.3048,
 * rounded) " ft"; the iPhone's unit system is the region's (RECORD -348).
 */
fun altitudeText(meters: Double, unit: DistanceUnit): String = when (unit) {
    DistanceUnit.KILOMETERS -> "${meters.roundToLong()} m"
    DistanceUnit.MILES -> "${(meters * 10_000 / 3_048).roundToLong()} ft"
}
