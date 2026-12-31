// WidgetBridge — tells WidgetKit to redraw, and says if any of our widgets is on a screen (Kotlin loads nothing otherwise).
// Without the App Group (IOS_HOME off) Kotlin never gets a handler, so nothing here runs.
// Created by Andrew Abo Alhana — AA
import Foundation
import WidgetKit
import Shared

final class WidgetBridge: NSObject, IosWidgetHandler {
    static let shared = WidgetBridge()

    func reload() { WidgetCenter.shared.reloadAllTimelines() }

    func hasWidgets(callback: IosBoolCallback) {
        WidgetCenter.shared.getCurrentConfigurations { r in
            let any = ((try? r.get()) ?? []).isEmpty == false
            DispatchQueue.main.async { callback.onResult(value: any) }
        }
    }

    /// Items ticked on the widget → server, then fresh content.
    @MainActor static func sendPending() async {
        await withCheckedContinuation { (c: CheckedContinuation<Void, Never>) in IosHomeEntryKt.refreshHomeWidgets(done: Done { c.resume() }) }
    }
}

/// Kotlin calls it once.
final class Done: NSObject, IosDoneCallback {
    private var run: (() -> Void)?
    init(_ run: @escaping () -> Void) { self.run = run }
    func onDone() { let r = run; run = nil; r?() }
}
