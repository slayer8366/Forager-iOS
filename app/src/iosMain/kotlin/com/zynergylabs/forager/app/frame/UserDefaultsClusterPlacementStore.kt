package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/**
 * The cluster's placement in the app's settings file (step 5, RECORD -409 Q7; `settings/IosSettings.kt`; the class keeps its
 * name from before, when it was on `NSUserDefaults`), portrait and landscape under their own keys. Portrait: Android's keys
 * (`data/repository/DataStoreMapPreferencesRepository.kt:223`, `:224`, pre-main 88cea1aa5). Landscape: the iPhone's own,
 * since Android's landscape side is the punch-hole side and the iPhone's is the left (seam S2).
 */
class UserDefaultsClusterPlacementStore(
    private val store: SettingsStore = IosSettings,
) : ClusterPlacementStore {
    private fun sideKey(landscape: Boolean) = if (landscape) LANDSCAPE_ON_LEFT else PORTRAIT_ON_LEFT
    private fun offsetKey(landscape: Boolean) = if (landscape) LANDSCAPE_OFFSET_DP else PORTRAIT_OFFSET_DP

    override fun read(landscape: Boolean): ClusterPlacement? {
        val onLeft = store.boolean(sideKey(landscape)) ?: return null
        val offset = store.double(offsetKey(landscape)) ?: return null
        return ClusterPlacement(onLeft = onLeft, offsetDp = offset.toFloat())
    }

    override fun write(landscape: Boolean, placement: ClusterPlacement) {
        store.putBoolean(sideKey(landscape), placement.onLeft)
        store.putDouble(offsetKey(landscape), placement.offsetDp.toDouble())
    }

    override fun clear() {
        listOf(false, true).forEach {
            store.putBoolean(sideKey(it), null)
            store.putDouble(offsetKey(it), null)
        }
    }

    companion object {
        const val PORTRAIT_ON_LEFT = "map.icon_cluster.portrait_left"
        const val PORTRAIT_OFFSET_DP = "map.icon_cluster.portrait_offset_dp"
        const val LANDSCAPE_ON_LEFT = "frame.cluster.landscape.onLeft"
        const val LANDSCAPE_OFFSET_DP = "frame.cluster.landscape.offsetDp"
    }
}
