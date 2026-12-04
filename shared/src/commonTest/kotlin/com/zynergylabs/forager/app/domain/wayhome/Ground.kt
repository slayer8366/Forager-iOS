package com.zynergylabs.forager.app.domain.wayhome

import com.zynergylabs.forager.app.domain.GeoDistance
import com.zynergylabs.forager.app.domain.model.LatLng

// The part of Forager's `Ground` (app/src/test/.../domain/wayhome/WayHomeFakes.kt at the pin) that the copied ClimbWalks
// uses: its base, perDegree and at, the lines as Forager's (dispatch 2026-12-04-way-back-ios). The rest of that file (the
// regions, trails and java.io.File) names :app types and stays there.
/** Synthetic ground for the way-home tests: metres east and north of [BASE], in W125_N45 (dispatch 2026-10-23-09 Amendment 1). */
internal object Ground {
    val BASE = LatLng(45.02, -120.01)
    private val perDegree = GeoDistance.metersPerDegree(BASE.lat)

    fun at(east: Double, north: Double) = LatLng(BASE.lat + north / perDegree.lat, BASE.lng + east / perDegree.lng)
}
