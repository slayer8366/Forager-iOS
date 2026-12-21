package com.zynergylabs.forager.app.frame

import platform.Foundation.NSUserDefaults

/**
 * P6b: the chosen map type's store, one string under Android's key `map.basemap` ([MAP_TYPE_STORE_KEY]) in `NSUserDefaults`,
 * as Android keeps it in its `map_preferences` (`DataStoreMapPreferencesRepository.kt:149-155`). iPhone has no older key to move.
 */
class UserDefaultsMapTypeKeyStore(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : MapTypeKeyStore {
    override fun read(): String? = defaults.stringForKey(MAP_TYPE_STORE_KEY)

    override fun write(key: String) = defaults.setObject(key, MAP_TYPE_STORE_KEY)

    /** The UI tests' reset (debug only): nothing stored, as on a new phone. */
    internal fun clear() = defaults.removeObjectForKey(MAP_TYPE_STORE_KEY)
}
