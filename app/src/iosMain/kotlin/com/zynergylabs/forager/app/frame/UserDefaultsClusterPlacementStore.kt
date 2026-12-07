package com.zynergylabs.forager.app.frame

import platform.Foundation.NSUserDefaults

/** The cluster's placement in `NSUserDefaults`, portrait and landscape under their own keys. */
class UserDefaultsClusterPlacementStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : ClusterPlacementStore {
    private fun sideKey(landscape: Boolean) = "frame.cluster.${orientation(landscape)}.onLeft"
    private fun offsetKey(landscape: Boolean) = "frame.cluster.${orientation(landscape)}.offsetDp"
    private fun orientation(landscape: Boolean) = if (landscape) "landscape" else "portrait"

    override fun read(landscape: Boolean): ClusterPlacement? {
        if (defaults.objectForKey(sideKey(landscape)) == null || defaults.objectForKey(offsetKey(landscape)) == null) return null
        return ClusterPlacement(
            onLeft = defaults.boolForKey(sideKey(landscape)),
            offsetDp = defaults.doubleForKey(offsetKey(landscape)).toFloat(),
        )
    }

    override fun write(landscape: Boolean, placement: ClusterPlacement) {
        defaults.setBool(placement.onLeft, sideKey(landscape))
        defaults.setDouble(placement.offsetDp.toDouble(), offsetKey(landscape))
    }

    override fun clear() {
        listOf(false, true).forEach {
            defaults.removeObjectForKey(sideKey(it))
            defaults.removeObjectForKey(offsetKey(it))
        }
    }
}
