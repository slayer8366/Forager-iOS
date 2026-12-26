package com.zynergylabs.forager.app.settings

import com.zynergylabs.forager.app.alert.IosOffTrackReminder
import com.zynergylabs.forager.app.alert.IosSundownPreferences
import com.zynergylabs.forager.app.frame.UserDefaultsClusterPlacementStore
import com.zynergylabs.forager.app.frame.UserDefaultsMapTypeKeyStore
import com.zynergylabs.forager.app.frame.frameTestArgumentsAllowed
import com.zynergylabs.forager.app.night.UserDefaultsAppThemePreferences
import com.zynergylabs.forager.app.offline.IosLastPick
import com.zynergylabs.forager.app.record.UserDefaultsOnceFlags
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.runBlocking
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplication
import platform.UIKit.UILabel
import platform.UIKit.UIAccessibilityIdentificationProtocol
import platform.UIKit.accessibilityLabel
import platform.UIKit.isAccessibilityElement
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

/** The UI tests' argument (debug only): the settings file removed and the old store given [PLANTED_OLD_VALUES], before the store opens. */
const val SETTINGS_TEST_PLANT_OLD_ARGUMENT = "settings-test-plant-old"

/** The UI tests' argument (debug only): the settings file and every old key removed before the store opens; a new phone's start. */
const val SETTINGS_TEST_RESET_ARGUMENT = "settings-test-reset"

/** The UI tests' argument (debug only): the `settings.probe` element, what the store read at this launch. */
const val SETTINGS_TEST_PROBE_ARGUMENT = "settings-test-probe"

/** The track id of the planted end-failed flag. */
const val PLANTED_TRACK_ID = "settings-probe-track"

/**
 * One value of every kind, as 9873677's store classes wrote them (types included), none of them a default: what the UI test
 * plants and then expects to arrive (`SettingsStoreUITests`). The map type is Trail (the default's key, stored), so the
 * launch asks no tile server for another map.
 */
internal fun plantOldValues(defaults: NSUserDefaults) {
    defaults.setObject("DARK", "forager.theme.mode")
    defaults.setInteger(45, "forager.sundown.darknessMarginMinutes")
    defaults.setBool(false, "forager.sundown.alertsEnabled")
    defaults.setBool(false, "forager.offTrack.reminderEnabled")
    defaults.setObject("trail", "map.basemap")
    defaults.setBool(true, "frame.cluster.portrait.onLeft")
    defaults.setDouble(12.5, "frame.cluster.portrait.offsetDp")
    defaults.setBool(false, "frame.cluster.landscape.onLeft")
    defaults.setDouble(-7.25, "frame.cluster.landscape.offsetDp")
    defaults.setDouble(45.5, "offlinePicker.lastLat")
    defaults.setDouble(-122.25, "offlinePicker.lastLng")
    defaults.setInteger(12, "offlinePicker.lastRadiusKm")
    defaults.setBool(true, "record.w6-shown")
    defaults.setBool(true, "$END_FAILED_PREFIX$PLANTED_TRACK_ID")
}

/** Removes every old key, the table's and the end-failed flags'. */
internal fun removeOldKeys(defaults: NSUserDefaults) = oldKeysPresent(defaults).forEach { defaults.removeObjectForKey(it) }

/** The UI tests' arguments acting on the file and the old store before the store opens; a Release build ignores them. */
internal fun prepareSettingsTestStore(arguments: List<String>, io: SettingsFileIo, defaults: NSUserDefaults) {
    if (!frameTestArgumentsAllowed()) return
    val plant = SETTINGS_TEST_PLANT_OLD_ARGUMENT in arguments
    val reset = SETTINGS_TEST_RESET_ARGUMENT in arguments
    if (!plant && !reset) return
    io.remove()
    removeOldKeys(defaults)
    if (plant) plantOldValues(defaults)
    println("SETTINGS: the UI tests' ${if (plant) "planted old values" else "clean start"}")
}

/**
 * The probe's text: each value as its store class reads it now (`values.` part), where each key's value came from at this
 * launch (`from.`), how many the move carried, and how many old keys are left in [defaults].
 */
internal fun settingsProbeText(origins: Map<String, SettingOrigin>, carried: Int, defaults: NSUserDefaults): String {
    val sundown = IosSundownPreferences()
    val portrait = UserDefaultsClusterPlacementStore().read(landscape = false)
    val landscape = UserDefaultsClusterPlacementStore().read(landscape = true)
    val pick = IosLastPick.load()
    val flags = UserDefaultsOnceFlags()
    val parts = listOf(
        "theme" to UserDefaultsAppThemePreferences().read().name,
        "margin" to runBlocking { sundown.getDarknessMarginMinutes().getOrNull() }.toString(),
        "alerts" to runBlocking { sundown.getAlertsEnabled().getOrNull() }.toString(),
        "reminder" to IosOffTrackReminder().enabledNow().toString(),
        "basemap" to UserDefaultsMapTypeKeyStore().read().toString(),
        "portrait" to portrait?.let { "${it.onLeft}/${it.offsetDp}" }.toString(),
        "landscape" to landscape?.let { "${it.onLeft}/${it.offsetDp}" }.toString(),
        "lastPick" to pick?.let { "${it.lat}/${it.lng}/${it.radiusKm}" }.toString(),
        "w6" to flags.isSet("record.w6-shown").toString(),
        "endFailed" to flags.isSet("$END_FAILED_PREFIX$PLANTED_TRACK_ID").toString(),
    )
    val from = origins.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value.name.lowercase()}" }
    return parts.joinToString(";") { "${it.first}=${it.second}" } + ";carried=$carried;from=$from;oldLeft=${oldKeysPresent(defaults).size}"
}

private var probeWindow: UIWindow? = null

/**
 * Under [SETTINGS_TEST_PROBE_ARGUMENT] in a debug build: a second window, 1 by 1 point at the top left, taking no touch, with
 * one label `settings.probe` (the night tests' later window is the precedent, `night/NightProbe.kt:61-74`). Made after the
 * frame's controller, on the main queue, so the scene exists; read once (the store's open is what it reports).
 */
@OptIn(ExperimentalForeignApi::class)
fun installSettingsProbeIfAsked(arguments: List<String>) {
    if (!frameTestArgumentsAllowed() || SETTINGS_TEST_PROBE_ARGUMENT !in arguments) return
    NSOperationQueue.mainQueue.addOperationWithBlock {
        val scene = UIApplication.sharedApplication.connectedScenes.firstOrNull { it is UIWindowScene } as? UIWindowScene
        if (scene == null) {
            println("SETTINGS: no scene for the probe")
            return@addOperationWithBlock
        }
        val text = settingsProbeText(IosSettings.origins(), IosSettings.carriedCount, NSUserDefaults.standardUserDefaults)
        val label = UILabel(CGRectMake(0.0, 0.0, 1.0, 1.0))
        (label as UIAccessibilityIdentificationProtocol).accessibilityIdentifier = "settings.probe"
        label.accessibilityLabel = text
        label.isAccessibilityElement = true
        val window = UIWindow(windowScene = scene)
        window.setFrame(CGRectMake(0.0, 0.0, 1.0, 1.0))
        window.userInteractionEnabled = false
        window.addSubview(label)
        window.setHidden(false)
        probeWindow = window
        println("SETTINGS PROBE: $text")
    }
}
