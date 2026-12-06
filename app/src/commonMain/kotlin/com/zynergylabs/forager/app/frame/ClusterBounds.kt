package com.zynergylabs.forager.app.frame

/**
 * Where the cluster may be (pre-build section 2; Android's `clampBelowChromeVerticalOffset` and `release` in
 * `AvailabilityMapIconCluster.kt`). The cluster rests centred in the window and moves by a vertical offset; all values are
 * pixels from the window's top.
 */
data class ClusterBounds(
    val boxHeightPx: Float,
    val clusterHeightPx: Float,
    /** The highest the cluster's top may go: the strip's bottom. */
    val topLimitPx: Float,
    /** The lowest its bottom may go: [clusterBottomLimitPx]. */
    val bottomLimitPx: Float,
)

/** [offsetPx] clamped so the cluster lies between the limits; a cluster taller than the room keeps its top at the top limit. */
fun clampClusterOffset(offsetPx: Float, bounds: ClusterBounds): Float {
    val up = bounds.topLimitPx - (bounds.boxHeightPx - bounds.clusterHeightPx) / 2f
    val down = bounds.bottomLimitPx - (bounds.boxHeightPx + bounds.clusterHeightPx) / 2f
    if (down < up) return up
    return offsetPx.coerceIn(up, down)
}

/**
 * The lowest the cluster's bottom may go: the tab bar's top, or with no tab bar ([tabBarTopPx] null, fullscreen) the top
 * of the bottom inset (the home indicator). Never below the bottom inset either way.
 */
fun clusterBottomLimitPx(boxHeightPx: Float, tabBarTopPx: Float?, bottomInsetPx: Float): Float {
    val aboveHomeIndicator = boxHeightPx - bottomInsetPx
    // PLANTED CONTROL (app-map-frame-plant only, never merged): the tab bar is ignored, so the cluster may go under it.
    return aboveHomeIndicator
}

/** Android's side snap: a sideways drag of [thresholdPx] or more towards the other side moves the cluster there. */
fun clusterOnLeftAfterDrag(onLeft: Boolean, horizontalDragPx: Float, thresholdPx: Float): Boolean = when {
    horizontalDragPx <= -thresholdPx -> true
    horizontalDragPx >= thresholdPx -> false
    else -> onLeft
}

/** Android's 96 dp: more than a light brush, so a sideways slip while dragging up or down does not change the side. */
const val CLUSTER_SIDE_SNAP_DP = 96f
