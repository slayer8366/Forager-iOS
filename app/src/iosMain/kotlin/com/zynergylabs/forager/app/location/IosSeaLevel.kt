package com.zynergylabs.forager.app.location

import com.zynergylabs.forager.app.domain.SeaLevelConverter
import com.zynergylabs.forager.app.domain.SeaLevelHeight
import kotlin.concurrent.AtomicReference

/**
 * Core Location's own sea-level conversion, for showing a height (the strip's altitude; pre-build
 * `docs/audits/2026-12-10-strip-altitude-ios.md`). Every reading that becomes a fix, from any tracker (the frame's or a
 * recording's), records the geoid's depth there: `CLLocation.altitude` minus `ellipsoidalAltitude`, both valid under the same
 * vertical-accuracy rule. The depth changes by about a centimetre across a walk (Forager's altitude report, row 8), so the
 * latest serves the next fix. Nothing stored changes: fixes keep the ellipsoid height (RECORD -337).
 */
object IosSeaLevel {
    private val depth = AtomicReference<Double?>(null)

    /** Records the depth from [reading] when it carries both heights. */
    fun record(reading: CoreLocationReading) {
        val sea = reading.seaLevelAltitudeMeters ?: return
        val raw = reading.altitudeMeters ?: return
        depth.value = sea - raw
    }

    /** The latest depth, or null before any reading carried both heights. */
    val depthMeters: Double? get() = depth.value

    /** For tests: forget the depth. */
    fun reset() {
        depth.value = null
    }
}

/**
 * `:shared`'s [SeaLevelConverter] from Core Location's own conversion ([IosSeaLevel]): sea level is the raw height plus the
 * latest depth; no raw height is [SeaLevelHeight.NoHeight]; before any depth, [SeaLevelHeight.Unsupported] (then Android's
 * rule shows the fix's own height, `LiveHeight.kt:22` to `:33` there).
 */
object IosSeaLevelConverter : SeaLevelConverter {
    override suspend fun seaLevel(lat: Double, lng: Double, rawMeters: Double?): SeaLevelHeight {
        val raw = rawMeters ?: return SeaLevelHeight.NoHeight
        val d = IosSeaLevel.depthMeters ?: return SeaLevelHeight.Unsupported
        return SeaLevelHeight.Known(raw + d, d)
    }
}
