package com.zynergylabs.forager.app.frame

import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/**
 * P6b: the chosen map type's store, one string under Android's key `map.basemap` ([MAP_TYPE_STORE_KEY]), as Android keeps it
 * in its `map_preferences` (`DataStoreMapPreferencesRepository.kt:149-155`); since step 5 in the app's settings file
 * (RECORD -409 Q7; `settings/IosSettings.kt`; the class keeps its name from before, when it was on `NSUserDefaults`).
 */
class UserDefaultsMapTypeKeyStore(
    private val store: SettingsStore = IosSettings,
) : MapTypeKeyStore {
    override fun read(): String? = store.string(MAP_TYPE_STORE_KEY)

    override fun write(key: String) = store.putString(MAP_TYPE_STORE_KEY, key)

    /** The UI tests' reset (debug only): nothing stored, as on a new phone. */
    internal fun clear() = store.putString(MAP_TYPE_STORE_KEY, null)
}
