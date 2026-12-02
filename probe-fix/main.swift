// Probe A (dispatch 2026-12-02-step1-probes; RECORD -253): what a simulated Core Location fix carries, in the foreground
// and in the background. Throwaway, branch probe/a-fix, never merged. Built with swiftc (no Xcode project) by
// probe-fix/build-and-run.sh on a macOS runner; every result is "simulator-checked".
import CoreLocation
import UIKit

final class FixLog {
    static let shared = FixLog()
    private let handle: FileHandle?
    private init() {
        let docs = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        let url = docs.appendingPathComponent("fixes.tsv")
        FileManager.default.createFile(atPath: url.path, contents: nil)
        handle = try? FileHandle(forWritingTo: url)
    }
    func write(_ line: String) {
        let text = line + "\n"
        handle?.write(text.data(using: .utf8)!)
        try? handle?.synchronize()
        print(line)
        fflush(stdout)
        NSLog("PROBEFIX %@", line)
    }
}

func stateName(_ s: UIApplication.State) -> String {
    switch s {
    case .active: return "foreground-active"
    case .inactive: return "foreground-inactive"
    case .background: return "background"
    @unknown default: return "unknown"
    }
}

final class Watcher: NSObject, CLLocationManagerDelegate {
    let manager = CLLocationManager()
    var count = 0

    func start() {
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyBest
        manager.distanceFilter = kCLDistanceFilterNone
        manager.activityType = .fitness
        manager.allowsBackgroundLocationUpdates = true
        manager.pausesLocationUpdatesAutomatically = false
        manager.showsBackgroundLocationIndicator = true
        FixLog.shared.write("# start authorizationStatus=\(manager.authorizationStatus.rawValue) " +
            "accuracyAuthorization=\(manager.accuracyAuthorization.rawValue) " +
            "allowsBackgroundLocationUpdates=\(manager.allowsBackgroundLocationUpdates) " +
            "pausesLocationUpdatesAutomatically=\(manager.pausesLocationUpdatesAutomatically) " +
            "backgroundModes=\(Bundle.main.object(forInfoDictionaryKey: "UIBackgroundModes") ?? "none")")
        FixLog.shared.write([
            "n", "appState", "receivedAt", "timestampRaw", "timestampISO", "timestampMillisPart", "horizontalAccuracy",
            "verticalAccuracy", "speed", "speedAccuracy", "course", "courseAccuracy", "altitude", "ellipsoidalAltitude",
            "floor", "isSimulatedBySoftware", "isProducedByAccessory", "latitude", "longitude",
        ].joined(separator: "\t"))
        manager.requestAlwaysAuthorization()
        manager.startUpdatingLocation()
    }

    func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        FixLog.shared.write("# authorization changed: status=\(manager.authorizationStatus.rawValue) " +
            "accuracyAuthorization=\(manager.accuracyAuthorization.rawValue) appState=\(stateName(UIApplication.shared.applicationState))")
    }

    func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        FixLog.shared.write("# error: \(error)")
    }

    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        let iso = ISO8601DateFormatter()
        iso.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        let now = Date().timeIntervalSince1970
        for loc in locations {
            count += 1
            let t = loc.timestamp.timeIntervalSince1970
            let millisPart = Int64((t * 1000).rounded()) % 1000
            let src = loc.sourceInformation
            FixLog.shared.write([
                String(count),
                stateName(UIApplication.shared.applicationState),
                String(format: "%.6f", now),
                String(format: "%.6f", t),
                iso.string(from: loc.timestamp),
                String(millisPart),
                String(loc.horizontalAccuracy),
                String(loc.verticalAccuracy),
                String(loc.speed),
                String(loc.speedAccuracy),
                String(loc.course),
                String(loc.courseAccuracy),
                String(loc.altitude),
                String(loc.ellipsoidalAltitude),
                loc.floor.map { String($0.level) } ?? "nil",
                src.map { String($0.isSimulatedBySoftware) } ?? "nil(sourceInformation)",
                src.map { String($0.isProducedByAccessory) } ?? "nil(sourceInformation)",
                String(format: "%.6f", loc.coordinate.latitude),
                String(format: "%.6f", loc.coordinate.longitude),
            ].joined(separator: "\t"))
        }
    }
}

@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    let watcher = Watcher()

    func application(_ application: UIApplication,
                     didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        let w = UIWindow(frame: UIScreen.main.bounds)
        let vc = UIViewController()
        vc.view.backgroundColor = .white
        let label = UILabel(frame: CGRect(x: 20, y: 100, width: 320, height: 40))
        label.text = "Probe A: fixes"
        vc.view.addSubview(label)
        w.rootViewController = vc
        w.makeKeyAndVisible()
        window = w
        watcher.start()
        return true
    }

    func applicationDidEnterBackground(_ application: UIApplication) {
        FixLog.shared.write("# applicationDidEnterBackground at \(String(format: "%.6f", Date().timeIntervalSince1970))")
    }

    func applicationWillEnterForeground(_ application: UIApplication) {
        FixLog.shared.write("# applicationWillEnterForeground at \(String(format: "%.6f", Date().timeIntervalSince1970))")
    }
}
