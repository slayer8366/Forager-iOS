package com.zynergylabs.forager.app.record.ui

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.WayBackView

/**
 * The UI tests' readout of the way back's layers (under `frame-ui-test` only; RECORD -382's failure, app run 49023186694
 * attempt 2): the points each line was last given, whether the route is current, the route's [version], whether the
 * line at Return's layer is in the map's style, and how much of the line at Return no line ahead lies over.
 */
data class WayBackProbe(
    val atReturn: Int,
    val ahead: Int,
    val current: Boolean,
    val version: Long,
    val atReturnPresent: Boolean,
    /** Length of the line at Return, in dp, that the line ahead and its casing do not touch; -1 while the map has no viewport. */
    val uncoveredDp: Int,
) {
    fun text(): String = "atReturn=$atReturn;ahead=$ahead"

    companion object {
        val NONE = WayBackProbe(atReturn = 0, ahead = 0, current = false, version = -1, atReturnPresent = false, uncoveredDp = 0)
    }
}

/** The line at Return's layer id as [wayBackLines] gives it for [view] and [dark], or null when that line is not drawn. */
fun atReturnLayerId(view: WayBackView?, dark: Boolean): String? = null

/** Whether the style's layers ([styleLayerIds]) hold [expectedId], the line at Return's current id. */
fun atReturnPresent(expectedId: String?, styleLayerIds: Iterable<String>): Boolean = false

/**
 * The length, in dp, of [atReturn] lying farther than [coverDp] from every segment of [ahead] (the line ahead's centre line):
 * there the grey line is clear of the line ahead and its casing. [metersPerDp] is the map's scale at the line.
 */
fun uncoveredLengthDp(atReturn: List<LatLng>, ahead: List<LatLng>, metersPerDp: Double, coverDp: Double): Double = 0.0
