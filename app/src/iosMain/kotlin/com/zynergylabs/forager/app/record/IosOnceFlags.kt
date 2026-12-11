package com.zynergylabs.forager.app.record

import platform.Foundation.NSUserDefaults

/** [OnceFlags] in the app's user defaults, so W6's "shown once" survives a relaunch. */
class UserDefaultsOnceFlags(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) : OnceFlags {
    override fun isSet(name: String): Boolean = defaults.boolForKey(name)

    override fun set(name: String) = defaults.setBool(true, forKey = name)

    override fun clear(name: String) = defaults.removeObjectForKey(name)
}
