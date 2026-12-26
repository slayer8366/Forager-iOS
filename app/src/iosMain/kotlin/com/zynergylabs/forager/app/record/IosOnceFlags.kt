package com.zynergylabs.forager.app.record

import com.zynergylabs.forager.app.settings.IosSettings
import com.zynergylabs.forager.app.settings.SettingsStore

/**
 * [OnceFlags] in the app's settings file (step 5, RECORD -409 Q7; `settings/IosSettings.kt`; the class keeps its name from
 * before, when it was on `NSUserDefaults`), so W6's "shown once" and a track's unwritten end survive a relaunch. The flags'
 * names are the callers' (`record.w6-shown`, `record.end-failed.<id>`); Android has no such keys.
 */
class UserDefaultsOnceFlags(private val store: SettingsStore = IosSettings) : OnceFlags {
    override fun isSet(name: String): Boolean = store.boolean(name) == true

    override fun set(name: String) = store.putBoolean(name, true)

    override fun clear(name: String) = store.putBoolean(name, null)
}
