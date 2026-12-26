package com.zynergylabs.forager.app.settings

import kotlinx.coroutines.flow.Flow
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplicationProtectedDataDidBecomeAvailable

/**
 * The app's one settings store (seam S1): `Library/Application Support/Settings/settings.plist` (S3), opened at the first
 * read or put, not when a store class is made, so the UI tests' launch arguments act before it opens. Every store class
 * defaults to this object, so two instances of one class (the sundown settings are made twice: `alert/IosAlerts.kt:37`,
 * `step2/Step2Install.kt:55`) read and write the same values.
 */
object IosSettings : SettingsStore {
    private val opened: FileSettingsStore by lazy { openProcessStore() }

    /** Seam S4: the settings file could not be read as a whole and was started afresh; said once. Piece B posts it. */
    val settingsReset: Flow<Unit> get() = opened.settingsReset

    /** The debug probe's reading: where each value came from at this launch, and how many the move carried. */
    internal fun origins(): Map<String, SettingOrigin> = opened.origins()
    internal val carriedCount: Int get() = opened.carriedCount

    override fun string(key: String) = opened.string(key)
    override fun putString(key: String, value: String?) = opened.putString(key, value)
    override fun boolean(key: String) = opened.boolean(key)
    override fun putBoolean(key: String, value: Boolean?) = opened.putBoolean(key, value)
    override fun long(key: String) = opened.long(key)
    override fun putLong(key: String, value: Long?) = opened.putLong(key, value)
    override fun double(key: String) = opened.double(key)
    override fun putDouble(key: String, value: Double?) = opened.putDouble(key, value)
    override val changes: Flow<String> get() = opened.changes
    override fun clear() = opened.clear()
}

private fun openProcessStore(): FileSettingsStore {
    val log: (String) -> Unit = { println("SETTINGS: $it") }
    val path = defaultSettingsPath()
    val io = PlistSettingsFileIo(path)
    val defaults = NSUserDefaults.standardUserDefaults
    prepareSettingsTestStore(NSProcessInfo.processInfo.arguments.map { it.toString() }, io, defaults)
    val store = FileSettingsStore.open(io, defaults, { protectedDataAvailableNow(log) }, log)
    println("SETTINGS: opened (${store.mode}); carried ${store.carriedCount}")
    // Case 1 and 4 of FileSettingsStore: read again once the phone's protected data can be read.
    NSNotificationCenter.defaultCenter.addObserverForName(UIApplicationProtectedDataDidBecomeAvailable, null, NSOperationQueue.mainQueue) { _ ->
        store.retry()
    }
    return store
}
