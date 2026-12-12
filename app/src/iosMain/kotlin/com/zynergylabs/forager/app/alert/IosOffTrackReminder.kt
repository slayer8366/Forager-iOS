package com.zynergylabs.forager.app.alert

import platform.Foundation.NSUserDefaults

/**
 * Settings' "Off-track reminder" on iOS (step 2's screen; report `docs/audits/2026-12-07-step2-screen-ios.md`, 1.4), where
 * Android keeps it in DataStore: on `NSUserDefaults`, on by default (Android's), read by the return watch at each decision
 * ([enabledNow]), so a change mid-walk applies to the next stray. Off, the alert is not delivered; the judge still runs.
 */
class IosOffTrackReminder(private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults) {
    fun enabledNow(): Boolean = if (defaults.objectForKey(KEY) == null) true else defaults.boolForKey(KEY)

    fun setEnabled(enabled: Boolean) = defaults.setBool(enabled, KEY)

    companion object {
        const val KEY = "forager.offTrack.reminderEnabled"
    }
}
