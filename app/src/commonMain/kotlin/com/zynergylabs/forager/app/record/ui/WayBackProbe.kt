package com.zynergylabs.forager.app.record.ui

import com.zynergylabs.forager.app.domain.model.LatLng
import com.zynergylabs.forager.app.record.WayBackView
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.hypot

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
    fun text(): String =
        "atReturn=$atReturn;ahead=$ahead;current=${if (current) 1 else 0};version=$version;" +
            "atReturnPresent=${if (atReturnPresent) 1 else 0};uncoveredDp=$uncoveredDp"

    companion object {
        val NONE = WayBackProbe(atReturn = 0, ahead = 0, current = false, version = -1, atReturnPresent = false, uncoveredDp = 0)
    }
}

/** The line at Return's layer id as [wayBackLines] gives it for [view] and [dark], or null when that line is not drawn. */
fun atReturnLayerId(view: WayBackView?, dark: Boolean): String? = atReturnTag(view, dark)?.let { AT_RETURN_LAYER_PREFIX + it }

/** Whether the style's layers ([styleLayerIds]) hold [expectedId], the line at Return's current id. */
fun atReturnPresent(expectedId: String?, styleLayerIds: Iterable<String>): Boolean = expectedId != null && expectedId in styleLayerIds

/**
 * The length, in dp, of [atReturn] lying farther than [coverDp] from every segment of [ahead] (the line ahead's centre line):
 * there the grey line is clear of the line ahead and its casing. [metersPerDp] is the map's scale at the line.
 */
fun uncoveredLengthDp(atReturn: List<LatLng>, ahead: List<LatLng>, metersPerDp: Double, coverDp: Double): Double {
    if (atReturn.size < 2) return 0.0
    // Local flat metres about the line's first point: the lines span metres to a few kilometres, where this is exact enough.
    val origin = atReturn[0]
    val cosLat = cos(origin.lat * PI / 180.0)
    fun xy(p: LatLng) = Pair((p.lng - origin.lng) * PI / 180.0 * EARTH_RADIUS_M * cosLat, (p.lat - origin.lat) * PI / 180.0 * EARTH_RADIUS_M)
    val line = atReturn.map(::xy)
    val over = ahead.map(::xy)
    val coverM = coverDp * metersPerDp
    fun distanceToAhead(x: Double, y: Double): Double {
        if (over.size < 2) return Double.POSITIVE_INFINITY
        var best = Double.POSITIVE_INFINITY
        for (i in 0 until over.lastIndex) {
            val (ax, ay) = over[i]
            val (bx, by) = over[i + 1]
            val dx = bx - ax
            val dy = by - ay
            val length2 = dx * dx + dy * dy
            val t = if (length2 == 0.0) 0.0 else (((x - ax) * dx + (y - ay) * dy) / length2).coerceIn(0.0, 1.0)
            best = minOf(best, hypot(x - (ax + t * dx), y - (ay + t * dy)))
        }
        return best
    }
    // Each segment walked in steps of at most a tenth of a metre; a step counts as clear when its middle is.
    var clearM = 0.0
    for (i in 0 until line.lastIndex) {
        val (ax, ay) = line[i]
        val (bx, by) = line[i + 1]
        val length = hypot(bx - ax, by - ay)
        if (length == 0.0) continue
        val steps = ceil(length / UNCOVERED_STEP_M).toInt()
        val step = length / steps
        for (k in 0 until steps) {
            val t = (k + 0.5) / steps
            if (distanceToAhead(ax + t * (bx - ax), ay + t * (by - ay)) > coverM) clearM += step
        }
    }
    return clearM / metersPerDp
}

private const val EARTH_RADIUS_M = 6_371_008.8
private const val UNCOVERED_STEP_M = 0.1
