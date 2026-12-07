package com.zynergylabs.forager.app.frame

import androidx.compose.runtime.Composable

/**
 * What later pieces plug into the frame (pre-build section 5, the seams J builds against). Every slot defaults to nothing,
 * and the frame draws nothing in a slot's place until it is filled.
 */
class MapFrameSlots(
    /** Under the cluster's buttons, inside its container (-305 Q1, "In the cluster"): Record above Return. */
    val clusterPill: (@Composable (onLeftSide: Boolean) -> Unit)? = null,
    /** Inside the strip's card, under a 1 dp line (Android's portrait navigation info). */
    val topCard: (@Composable () -> Unit)? = null,
    /** Map layers above the base style and below the position dot (the way back's line): MapLibre Compose layer content. */
    val mapLayers: (@Composable () -> Unit)? = null,
    /** The Tools tab's page in place of the empty one (Night Mode's Settings row, RECORD -336). It draws its own background. */
    val toolsPage: (@Composable () -> Unit)? = null,
)
