package com.zynergylabs.forager.app.offline

import com.zynergylabs.forager.app.domain.OfflineMapRepository
import com.zynergylabs.forager.app.domain.model.Region
import com.zynergylabs.forager.app.frame.MapScreenState
import com.zynergylabs.forager.app.journal.IosJournalTexts
import com.zynergylabs.forager.app.journal.OfflineMapsSlots
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/*
 * P5 (RECORD -390): the process's picker and its one download, over P3's repository on the app's database. Made once, where
 * the Journal is installed (JournalProcess.kt); the Journal's Offline maps part (P4) shows its Picker and reads its list
 * again on downloadsEnded.
 */

/**
 * The last area picked, in the app's settings file under Android's keys (`data/repository/DataStoreMapPreferencesRepository.kt:214`
 * to `:216`, pre-main 88cea1aa5; step 5, RECORD -409 Q7, `settings/IosSettings.kt`): the person's own choice, never logged.
 */
object IosLastPick : LastPickStore {
    private const val LAT = "offline_map.last_picked_lat"
    private const val LNG = "offline_map.last_picked_lng"
    private const val RADIUS = "offline_map.last_picked_radius_km"
    private val store: SettingsStore get() = IosSettings

    override fun load(): Region? {
        val lat = store.double(LAT) ?: return null
        val lng = store.double(LNG) ?: return null
        val radius = store.long(RADIUS)?.toInt() ?: 0
        return Region(lat, lng, OfflineMapRepository.clampRadiusKm(radius))
    }

    override fun save(region: Region) {
        store.putDouble(LAT, region.lat)
        store.putDouble(LNG, region.lng)
        store.putLong(RADIUS, region.radiusKm.toLong())
    }
}

/** One repository per [open], made at the first use. */
internal fun onceRepository(open: suspend () -> OfflineMapRepository): suspend () -> OfflineMapRepository {
    val lock = Mutex()
    var made: OfflineMapRepository? = null
    return { lock.withLock { made ?: open().also { made = it } } }
}

private var processSlots: IosOfflineMapsSlots? = null

/**
 * The process's offline maps slots for the Journal (P4's `productJournalState`): the picker and its one download over
 * [repository], the process's one repository (`processOfflineMapRepository`, P4's), the app's defaults and the frame's
 * position. Made once; later calls get the same.
 */
fun journalOfflineMapsSlots(frame: MapScreenState, repository: suspend () -> OfflineMapRepository): OfflineMapsSlots =
    processSlots ?: IosOfflineMapsSlots(
        downloads = OfflineDownloads(repository = repository, scope = MainScope(), lastPick = IosLastPick),
        position = { frame.position.value?.fix?.let { it.lat to it.lng } },
        // The iPhone's region's unit, as the Journal reads it (RECORD -348), in :shared's type.
        unit = {
            if (IosJournalTexts().unit == com.zynergylabs.forager.app.journal.DistanceUnit.KILOMETERS) {
                com.zynergylabs.forager.app.domain.model.DistanceUnit.KILOMETERS
            } else {
                com.zynergylabs.forager.app.domain.model.DistanceUnit.MILES
            }
        },
    ).also { processSlots = it }
