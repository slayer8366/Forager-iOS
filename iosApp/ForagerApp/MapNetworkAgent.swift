// The app's User-Agent on every map request (the owner, 2026-12-21: "Set it under the library (Recommended)"; Android's form,
// "Forager/<version> (iOS <version>; <app id>; <contact>)", net/AppUserAgent.kt there). The map library's header hook cannot
// carry it: the shipped FFI refuses "User-Agent" as a managed header and drops every header beside it (maplibre-native-ffi
// bindings/kotlin/v0.202610.0, src/runtime/runtime.cpp:1465-1491, :3332-3333). So this piece hands the library's network
// layer our agent instead, before the first map.
//
// How (read at maplibre-native 43e1060, the commit that FFI pins): the FFI's HTTP file source asks
// MLNNativeNetworkManager.sharedManager for its sessionConfiguration once, as it is built, and sends the configuration's
// HTTPAdditionalHeaders["User-Agent"] on every request in place of the library's own agent (src/platform/apple/
// http_file_source.mm:187-198, :430). The manager asks its weak delegate (native_apple_interface.h:19-57); nobody sets one in
// the FFI or in maplibre-compose 0.20.0, so it falls back to a test configuration (native_apple_interface.m:33-57). This
// delegate gives that same configuration with our agent added, and implements every required method of
// MLNNativeNetworkDelegate (the rest as no-ops). The class is not in a header we compile against, so it is found by name; if
// it or a selector is missing, nothing changes (the library keeps its own agent) and the probe says why (agentManager).
// The two lines that name the session configuration are the owner's allowance in the network tripwire, by this file's name
// and their whole text. Nothing here fetches anything: the library makes every request.
import Foundation
import ForagerApp

final class MapNetworkAgent: NSObject {
    /// The library's manager keeps its delegate weakly: this is the one strong reference, for the life of the process.
    private static var installed: MapNetworkAgent?

    private let userAgent: String

    private init(userAgent: String) {
        self.userAgent = userAgent
    }

    /// Before the first map (the source reads the configuration as it is built): sets the delegate, once per process, and
    /// reports "set" or "absent: <why>" to the Kotlin side's probe field.
    static func installBeforeTheFirstMap() {
        guard installed == nil else { return }
        let agent = MapNetworkAgent(userAgent: IosAppUserAgentKt.iosAppUserAgent())
        guard let managerClass = NSClassFromString("MLNNativeNetworkManager") as? NSObject.Type else {
            return IosAppUserAgentKt.reportMapNetworkAgent(state: "absent: no MLNNativeNetworkManager class")
        }
        let shared = NSSelectorFromString("sharedManager")
        guard managerClass.responds(to: shared),
              let manager = managerClass.perform(shared)?.takeUnretainedValue() as? NSObject else {
            return IosAppUserAgentKt.reportMapNetworkAgent(state: "absent: no sharedManager")
        }
        guard manager.responds(to: NSSelectorFromString("setDelegate:")) else {
            return IosAppUserAgentKt.reportMapNetworkAgent(state: "absent: no delegate property")
        }
        installed = agent
        manager.setValue(agent, forKey: "delegate")
        let taken = (manager.value(forKey: "delegate") as AnyObject?) === agent
        IosAppUserAgentKt.reportMapNetworkAgent(state: taken ? "set" : "absent: the delegate did not hold")
    }

    // MARK: MLNNativeNetworkDelegate, required

    /// The library's own fallback (native_apple_interface.m:33-42), with our agent as the session's User-Agent.
    @objc func sessionConfiguration() -> URLSessionConfiguration {
        let configuration = URLSessionConfiguration.default
        configuration.timeoutIntervalForResource = 30
        configuration.httpMaximumConnectionsPerHost = 8
        configuration.requestCachePolicy = .reloadIgnoringLocalCacheData
        configuration.urlCache = nil
        configuration.httpAdditionalHeaders = ["User-Agent": userAgent]
        return configuration
    }

    @objc(startDownloadEvent:type:) func startDownloadEvent(_ event: String, type: String) {}

    // The responses are taken as any object: naming their class would import it into the binary, which the tripwire's
    // import list does not hold.
    @objc(cancelDownloadEventForResponse:) func cancelDownloadEvent(forResponse response: AnyObject) {}

    @objc(stopDownloadEventForResponse:) func stopDownloadEvent(forResponse response: AnyObject) {}

    @objc(debugLog:) func debugLog(_ message: String) {}

    @objc(errorLog:) func errorLog(_ message: String) {}
}
