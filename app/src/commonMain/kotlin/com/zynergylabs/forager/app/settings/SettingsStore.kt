package com.zynergylabs.forager.app.settings

import kotlinx.coroutines.flow.Flow

/**
 * The app's settings, one store for every stored value (step 5, seam S1; RECORD -409 Q7, -411). On iOS it is one file kept
 * out of iCloud and device backups (`FileSettingsStore`, `IosSettings`), never `NSUserDefaults`.
 *
 * Each getter returns null when the key holds nothing, or holds a value of another type (that case is logged by the store, so
 * a value read as its default leaves a trace, as Android's `decodeStoredName` does). A null put removes the key. Reads are
 * safe from any thread; puts are made on the main thread. [changes] gives the key of every put.
 */
interface SettingsStore {
    fun string(key: String): String?

    fun putString(key: String, value: String?)

    fun boolean(key: String): Boolean?

    fun putBoolean(key: String, value: Boolean?)

    fun long(key: String): Long?

    fun putLong(key: String, value: Long?)

    fun double(key: String): Double?

    fun putDouble(key: String, value: Double?)

    /** The key that changed, after each put that reached the store. */
    val changes: Flow<String>

    /** Forgets every value: the UI tests' clean start only. */
    fun clear()
}
