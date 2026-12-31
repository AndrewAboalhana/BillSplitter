// GotItemIntent — the circle on a widget item. In the app's process it also tells the server; if iOS runs it inside the widget, the item waits in the
// App Group and the app sends it the next time it wakes.
// Created by Andrew Abo Alhana — AA
import AppIntents
import WidgetKit

@available(iOS 17.0, *)
struct GotItemIntent: AppIntent {
    static var title: LocalizedStringResource = "Got it"
    static var isDiscoverable = false

    @Parameter(title: "Item") var itemId: String
    init() {}
    init(itemId: String) { self.itemId = itemId }

    func perform() async throws -> some IntentResult {
        HomeGroupStore.markGot(itemId)
        WidgetCenter.shared.reloadAllTimelines()
        #if HOME_WIDGET
        await WidgetBridge.sendPending()
        #endif
        return .result()
    }
}

// Same intent, but in the app this makes iOS wake the app in the background instead of running it in the widget.
@available(iOS 17.0, *)
@available(iOSApplicationExtension, unavailable)
extension GotItemIntent: ForegroundContinuableIntent {}
