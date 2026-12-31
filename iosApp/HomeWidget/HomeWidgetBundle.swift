// HomeWidgetBundle — «هات معاك», «فواتير البيت», «بيتنا» for the Home Screen, and two small ones for the lock screen.
// The app pushes new content and reloads them; the timeline itself never refreshes on its own.
// Created by Andrew Abo Alhana — AA
import SwiftUI
import WidgetKit

struct HomeEntry: TimelineEntry { let date: Date; let data: HomeWidgetData; let art: HomeArt }

struct HomeProvider: TimelineProvider {
    private func now() -> HomeEntry { HomeEntry(date: .now, data: HomeGroupStore.read(), art: .stored()) }
    func placeholder(in context: Context) -> HomeEntry { now() }
    func getSnapshot(in context: Context, completion: @escaping (HomeEntry) -> Void) { completion(now()) }
    func getTimeline(in context: Context, completion: @escaping (Timeline<HomeEntry>) -> Void) { completion(Timeline(entries: [now()], policy: .never)) }
}

private struct Host: View {
    @Environment(\.widgetFamily) private var family
    let kind: HomeKind; let entry: HomeEntry
    var body: some View {
        HomeWidgetView(kind: kind, size: HomeSize(family), data: entry.data, art: entry.art)
            .containerBackground(for: .widget) { Color("WidgetCard") }
            .widgetURL(HomeLink.main(kind, HomeSize(family), entry.data))
    }
}

private extension HomeSize {
    init(_ f: WidgetFamily) {
        switch f {
        case .systemSmall: self = .small
        case .systemLarge: self = .large
        case .accessoryCircular: self = .circle
        case .accessoryRectangular: self = .strip
        default: self = .medium
        }
    }
}

struct ShoppingWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "home.shopping", provider: HomeProvider()) { Host(kind: .shopping, entry: $0) }
            .configurationDisplayName("widget.shopping.name").description("widget.shopping.about")
            .supportedFamilies([.systemSmall, .systemMedium, .accessoryCircular])
    }
}

struct BillsWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "home.bills", provider: HomeProvider()) { Host(kind: .bills, entry: $0) }
            .configurationDisplayName("widget.bills.name").description("widget.bills.about")
            .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular])
    }
}

struct HomeWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "home.all", provider: HomeProvider()) { Host(kind: .home, entry: $0) }
            .configurationDisplayName("widget.home.name").description("widget.home.about")
            .supportedFamilies([.systemLarge])
    }
}

@main
struct HomeWidgetBundle: WidgetBundle {
    var body: some Widget { ShoppingWidget(); BillsWidget(); HomeWidget() }
}
