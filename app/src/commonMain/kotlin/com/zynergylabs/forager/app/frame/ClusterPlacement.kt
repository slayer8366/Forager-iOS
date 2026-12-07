package com.zynergylabs.forager.app.frame

/** The cluster's side and height, kept across restarts (Android's RECORD -711 rule); the height in dp from the centred rest. */
data class ClusterPlacement(val onLeft: Boolean = false, val offsetDp: Float = 0f)

/** Where placements are kept: portrait and landscape apart, as Android keeps them. */
interface ClusterPlacementStore {
    fun read(landscape: Boolean): ClusterPlacement?
    fun write(landscape: Boolean, placement: ClusterPlacement)
    fun clear()
}

/** A store that keeps nothing past the process: for a host with nowhere to keep it. */
class MemoryClusterPlacementStore : ClusterPlacementStore {
    private val held = mutableMapOf<Boolean, ClusterPlacement>()
    override fun read(landscape: Boolean) = held[landscape]
    override fun write(landscape: Boolean, placement: ClusterPlacement) { held[landscape] = placement }
    override fun clear() = held.clear()
}
