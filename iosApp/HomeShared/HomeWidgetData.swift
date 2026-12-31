// HomeWidgetData — what the app leaves for the widget in the App Group: the content (HomeWidgetState as JSON), tile colours and pictures.
// Compiled into the app and the widget. The widget never talks to the server and never sees the session.
// Created by Andrew Abo Alhana — AA
import Foundation

struct HomeWidgetData: Codable, Equatable {
    struct Item: Codable, Equatable, Identifiable { let id: String; let key: String; let name: String; let amount: String }
    struct Bill: Codable, Equatable, Identifiable {
        let id: String; let kind: String; let title: String; let whenText: String; let soon: Bool; let late: Bool; let amount: String; let people: String; let mine: Bool
    }
    var groupId: String?
    var name = "", rtl = true, shoppingOn = false, billsOn = false, listLine = "", count = 0
    var items: [Item] = []
    var trip = "", tripHint = "", billsLine = ""
    var bills: [Bill] = []
}

enum HomeGroupStore {
    static let stateKey = "home_widget_state", tintsKey = "home_widget_tints", pendingKey = "home_widget_pending_got"

    static var groupId: String? { Bundle.main.object(forInfoDictionaryKey: "HomeAppGroup") as? String }
    static var defaults: UserDefaults? { groupId.flatMap { UserDefaults(suiteName: $0) } }

    static func read() -> HomeWidgetData {
        guard let raw = defaults?.string(forKey: stateKey), let d = raw.data(using: .utf8) else { return HomeWidgetData() }
        return (try? JSONDecoder().decode(HomeWidgetData.self, from: d)) ?? HomeWidgetData()
    }
    static func tints() -> [String: String] {
        guard let raw = defaults?.string(forKey: tintsKey), let d = raw.data(using: .utf8) else { return [:] }
        return (try? JSONDecoder().decode([String: String].self, from: d)) ?? [:]
    }
    static func pictureURL(_ key: String) -> URL? {
        guard let g = groupId else { return nil }
        return FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: g)?.appendingPathComponent("art/\(key.replacingOccurrences(of: ":", with: "_")).png")
    }

    /// Off the widget at once, and remembered until the app told the server.
    static func markGot(_ id: String) {
        var s = read()
        guard let d = defaults, s.items.contains(where: { $0.id == id }) else { return }
        s.items.removeAll { $0.id == id }; s.count = max(0, s.count - 1)
        s.listLine = s.count == 0 ? s.name : s.rtl ? "\(s.name)، فاضل \(s.count)" : "\(s.name), \(s.count) left"
        if let j = try? JSONEncoder().encode(s) { d.set(String(data: j, encoding: .utf8), forKey: stateKey) }
        d.set((d.stringArray(forKey: pendingKey) ?? []).filter { $0 != id } + [id], forKey: pendingKey)
    }
}
