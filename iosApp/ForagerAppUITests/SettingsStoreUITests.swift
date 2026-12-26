// Step 5, piece A (RECORD -409 Q7, -411; Labs/notes/ios-prebuild/2026-12-26-step5-seams.md, S1 to S4): the settings move out
// of NSUserDefaults into the backup-excluded settings file, on the app itself. A launch plants one value of every kind in the
// old store the way 9873677's classes wrote them (`settings-test-plant-old`, debug only) and reads `settings.probe`: every
// value arrived, each from the move, fourteen carried, no old key left. A relaunch with nothing planted: the same values,
// each now from the file, nothing carried, the old store still empty. The test's end launches once with
// `settings-test-reset`, so no later test starts on the planted values (Dark among them). Simulator-checked only.
import XCTest

final class SettingsStoreUITests: FrameUITestCase {
    static let plant = "settings-test-plant-old"
    static let reset = "settings-test-reset"
    static let probeArgument = "settings-test-probe"

    /// What the planted values read as through the store classes (SettingsTestRun.kt's plantOldValues).
    static let expected: [String: String] = [
        "theme": "DARK", "margin": "45", "alerts": "false", "reminder": "false", "basemap": "trail",
        "portrait": "true/12.5", "landscape": "false/-7.25", "lastPick": "45.5/-122.25/12", "w6": "true", "endFailed": "true",
    ]

    /// The new keys the fourteen values are kept under (the carry-over table, SettingsCarryOver.kt).
    static let keys = [
        "app_theme.mode", "sundown.darkness_margin_minutes", "sundown.alerts_enabled", "off_track_reminder.enabled", "map.basemap",
        "map.icon_cluster.portrait_left", "map.icon_cluster.portrait_offset_dp", "frame.cluster.landscape.onLeft",
        "frame.cluster.landscape.offsetDp", "offline_map.last_picked_lat", "offline_map.last_picked_lng",
        "offline_map.last_picked_radius_km", "record.w6-shown", "record.end-failed.settings-probe-track",
    ]

    override func setUp() {
        continueAfterFailure = false
        XCUIDevice.shared.orientation = .portrait
    }

    /// Leaves a new phone's settings behind: no file values, no old keys.
    override func tearDown() {
        let app = XCUIApplication()
        app.launchArguments = [FrameLaunch.frame, FrameLaunch.probe, Self.reset, Self.probeArgument]
        app.launch()
        _ = element(app, "settings.probe").waitForExistence(timeout: 60)
        app.terminate()
    }

    private func launchReading(_ extra: [String]) -> [String: String] {
        // No placement reset: it would clear the planted cluster values before the probe reads them.
        let app = launchFrame(extra + [Self.probeArgument], resetPlacement: false)
        let probe = element(app, "settings.probe")
        XCTAssertTrue(probe.waitForExistence(timeout: 30), "no settings.probe")
        let label = probe.label
        print("[settings] \(label)")
        var out: [String: String] = [:]
        for pair in label.split(separator: ";") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    private func origins(_ read: [String: String]) -> [String: String] {
        var out: [String: String] = [:]
        for pair in (read["from"] ?? "").split(separator: ",") {
            let kv = pair.split(separator: ":", maxSplits: 1).map(String.init)
            if kv.count == 2 { out[kv[0]] = kv[1] }
        }
        return out
    }

    func testOldValuesArriveThenPersistFromTheFileAndTheOldStoreIsEmpty() {
        let moved = launchReading([Self.plant])
        for (name, value) in Self.expected {
            XCTAssertEqual(moved[name], value, "after the move, \(name)")
        }
        XCTAssertEqual(moved["carried"], "14", "carried")
        XCTAssertEqual(moved["oldLeft"], "0", "old keys left after the move")
        let movedFrom = origins(moved)
        for key in Self.keys {
            XCTAssertEqual(movedFrom[key], "carried", "\(key) after the move: from")
        }

        let again = launchReading([])
        for (name, value) in Self.expected {
            XCTAssertEqual(again[name], value, "after the relaunch, \(name)")
        }
        XCTAssertEqual(again["carried"], "0", "carried at the relaunch")
        XCTAssertEqual(again["oldLeft"], "0", "old keys at the relaunch")
        let againFrom = origins(again)
        for key in Self.keys {
            XCTAssertEqual(againFrom[key], "file", "\(key) at the relaunch: from")
        }
    }
}
