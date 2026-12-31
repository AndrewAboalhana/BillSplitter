// HomeWidgetViews — draws HomeWidgetData in every size (design sheet "widgets"). Knows nothing about WidgetKit timelines, so it can be rendered in a test.
// Direction follows the app's language, not the iPhone's.
// Created by Andrew Abo Alhana — AA
import AppIntents
import SwiftUI

enum HomeKind { case shopping, bills, home }
enum HomeSize { case small, medium, large, circle, strip }

/// Pictures the app drew + the tile colours.
struct HomeArt {
    let picture: (String) -> UIImage?
    let tints: [String: String]
    static func stored() -> HomeArt { HomeArt(picture: { HomeGroupStore.pictureURL($0).flatMap { UIImage(contentsOfFile: $0.path) } }, tints: HomeGroupStore.tints()) }
}

/// billsplitter://home?group=…&tab=shop|bills&start=write|list|pay&bill=…  (handleHomeLink in IosHomeEntry.kt)
enum HomeLink {
    static func url(_ d: HomeWidgetData, tab: String, start: String? = nil, bill: String? = nil) -> URL {
        var c = URLComponents(); c.scheme = "billsplitter"; c.host = "home"
        c.queryItems = [("group", d.groupId), ("tab", tab), ("start", start), ("bill", bill)].compactMap { k, v in v.map { URLQueryItem(name: k, value: $0) } }
        return c.url ?? URL(string: "billsplitter://home")!
    }
    /// Where a press on the widget itself goes. A small widget is one button, so on a bill of mine it opens the payment.
    static func main(_ kind: HomeKind, _ size: HomeSize, _ d: HomeWidgetData) -> URL {
        if d.groupId == nil { return URL(string: "billsplitter://home")! }
        if kind != .bills { return url(d, tab: "shop", start: "list") }
        if size == .small, let b = d.bills.first, b.mine { return url(d, tab: "bills", start: "pay", bill: b.id) }
        return url(d, tab: "bills")
    }
}

private enum Ink {
    static let main = Color("WidgetInk"), sub = Color("WidgetSub"), soft = Color("WidgetSoft"), hair = Color("WidgetHair"), red = Color("WidgetRed")
    static let lime = Color(red: 0.776, green: 0.949, blue: 0.306), forest = Color(red: 0.059, green: 0.239, blue: 0.18), onForest = Color(red: 0.933, green: 0.953, blue: 0.933), onForest2 = Color(red: 0.71, green: 0.812, blue: 0.765)
}

private extension Text {
    func bold(_ size: CGFloat) -> Text { font(.custom("SplitReadex-SemiBold", fixedSize: size)) }
    func medium(_ size: CGFloat) -> Text { font(.custom("SplitReadex-Medium", fixedSize: size)) }
    func plain(_ size: CGFloat) -> Text { font(.custom("SplitReadex-Regular", fixedSize: size)) }
}

private extension Color {
    init(hex: String) {
        let v = Int(hex.dropFirst(), radix: 16) ?? 0xE2AE6C
        self.init(red: Double(v >> 16 & 255) / 255, green: Double(v >> 8 & 255) / 255, blue: Double(v & 255) / 255)
    }
}

struct HomeWidgetView: View {
    let kind: HomeKind, size: HomeSize, data: HomeWidgetData, art: HomeArt
    private func t(_ ar: String, _ en: String) -> String { data.rtl ? ar : en }

    var body: some View {
        content.environment(\.layoutDirection, data.rtl ? .rightToLeft : .leftToRight)
    }

    @ViewBuilder private var content: some View {
        if size == .circle { circle }
        else if size == .strip { strip }
        else if data.groupId == nil || (kind == .shopping && !data.shoppingOn) || (kind == .bills && !data.billsOn) { empty }
        else {
            switch (kind, size) {
            case (.shopping, .small): smallList
            case (.bills, .small): smallBill
            case (.shopping, _): VStack(alignment: .leading, spacing: 10) { header(data.trip.isEmpty ? t("هات معاك", "Shopping list") : data.trip, data.listLine, add: addLink); tiles }
            case (.bills, _): VStack(alignment: .leading, spacing: 9) { header(t("فواتير البيت", "Home bills"), data.billsLine, add: HomeLink.url(data, tab: "bills")); rows; Spacer(minLength: 0) }
            case (.home, _): all
            }
        }
    }

    // MARK: Sizes

    private var empty: some View {
        VStack(spacing: 8) {
            HStack(spacing: 10) { ForEach(["baladi-bread", "tomatoes", "milk"], id: \.self) { picture($0, 34) } }
            Text(t("البيت محتاج إيه؟", "What does home need?")).bold(size == .small ? 14 : 16).foregroundColor(Ink.main)
            Text(t("دوس واختار جروب البيت", "Tap to choose your home group")).plain(12).foregroundColor(Ink.sub).multilineTextAlignment(.center)
        }.frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private var smallList: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .top) {
                Text("\(data.count)").bold(38).foregroundColor(Ink.main).frame(height: 40)
                Spacer(); plus
            }
            Text(data.count == 0 ? t("مفيش حاجة ناقصة", "Nothing missing") : t("في الليستة", "on the list")).medium(14).foregroundColor(Ink.main).padding(.top, 4)
            Spacer(minLength: 0)
            HStack(spacing: 8) { ForEach(data.items.prefix(3)) { picture($0.key, 36).accessibilityLabel($0.name) }; Spacer(minLength: 0) }
        }
    }

    private var smallBill: some View {
        Group {
            if let b = data.bills.first {
                VStack(alignment: .leading, spacing: 0) {
                    tile("bill-" + b.kind, 40)
                    Spacer(minLength: 4)
                    Text(line(b)).bold(14).foregroundColor(b.late ? Ink.red : Ink.main).lineLimit(1).minimumScaleFactor(0.8)
                    Text(b.amount.isEmpty ? b.people : b.amount).plain(12).foregroundColor(Ink.sub).lineLimit(1)
                    pill(b.mine ? t("دفعتها", "I paid") : t("افتح", "Open"), lime: b.mine).frame(maxWidth: .infinity).background(b.mine ? Ink.lime : Ink.soft, in: Capsule()).padding(.top, 8)
                }
            } else { done(t("مفيش فواتير جاية", "No bills coming up")) }
        }
    }

    private var all: some View {
        VStack(alignment: .leading, spacing: 12) {
            header(data.name, short, add: addLink)
            if !data.trip.isEmpty {
                HStack(spacing: 8) {
                    VStack(alignment: .leading, spacing: 1) { Text(data.trip).bold(14).foregroundColor(Ink.onForest); Text(data.tripHint).plain(12).foregroundColor(Ink.onForest2) }.lineLimit(1)
                    Spacer(minLength: 0)
                    Link(destination: addLink) { pill(t("هات معاك…", "Bring…"), lime: true) }
                }.padding(.leading, 14).padding(.trailing, 10).padding(.vertical, 9).background(Ink.forest, in: RoundedRectangle(cornerRadius: 20))
            }
            if data.shoppingOn { tiles.frame(maxHeight: 96) }
            if data.billsOn && !data.bills.isEmpty { Ink.hair.frame(height: 1); rows }
            Spacer(minLength: 0)
        }
    }

    /// Lock screen: how many things are missing.
    private var circle: some View {
        VStack(spacing: 0) { Image(systemName: "bag").font(.system(size: 14, weight: .medium)); Text("\(data.count)").bold(20) }
            .accessibilityElement().accessibilityLabel(t("في الليستة \(data.count)", "\(data.count) on the list"))
    }

    /// Lock screen: the next bill. No amount there, whatever the setting.
    private var strip: some View {
        HStack(spacing: 8) {
            Image(systemName: "calendar").font(.system(size: 16, weight: .medium))
            VStack(alignment: .leading, spacing: 0) {
                if let b = data.bills.first { Text(line(b)).bold(14); Text(b.people).plain(12).opacity(0.8) } else { Text(t("مفيش فواتير جاية", "No bills coming up")).bold(13) }
            }.lineLimit(1).minimumScaleFactor(0.8)
            Spacer(minLength: 0)
        }
    }

    /// "الكهربا، بكرة" / "Electricity, tomorrow".
    private func line(_ b: HomeWidgetData.Bill) -> String { data.rtl ? "\(b.title)، \(b.whenText)" : "\(b.title), \(b.whenText.lowercased())" }

    // MARK: Parts

    private var addLink: URL { HomeLink.url(data, tab: "shop", start: "write") }
    private var short: String { data.shoppingOn ? data.listLine.replacingOccurrences(of: data.name + "، ", with: "").replacingOccurrences(of: data.name + ", ", with: "") : data.billsLine }

    private var plus: some View {
        Image(systemName: "plus").font(.system(size: 17, weight: .semibold)).foregroundColor(Ink.forest).frame(width: 36, height: 36).background(Ink.lime, in: RoundedRectangle(cornerRadius: 13))
            .accessibilityLabel(t("ضيف", "Add"))
    }

    private func header(_ title: String, _ line: String, add: URL) -> some View {
        HStack(spacing: 8) {
            VStack(alignment: .leading, spacing: 1) { Text(title).bold(16).foregroundColor(Ink.main); if line != title { Text(line).plain(12).foregroundColor(Ink.sub) } }.lineLimit(1)
            Spacer(minLength: 0)
            Link(destination: add) { plus }
        }
    }

    @ViewBuilder private var tiles: some View {
        if data.items.isEmpty { done(t("مفيش حاجة ناقصة", "Nothing missing")) } else {
            HStack(spacing: 8) {
                ForEach(data.items.prefix(4)) { i in
                    Button(intent: GotItemIntent(itemId: i.id)) {
                        VStack(spacing: 3) {
                            picture(i.key, 40)
                            Text(i.amount).medium(11.5).foregroundColor(Ink.main).lineLimit(1).minimumScaleFactor(0.75)
                        }
                        .padding(.horizontal, 4).padding(.top, 6).frame(maxWidth: .infinity, maxHeight: .infinity)
                        .background(gradient(i.key), in: RoundedRectangle(cornerRadius: 18))
                        .overlay(alignment: .topLeading) { Circle().strokeBorder(Ink.main.opacity(0.75), lineWidth: 1.4).background(Circle().fill(Color("WidgetCard"))).frame(width: 18, height: 18).padding(5) }
                    }.buttonStyle(.plain).accessibilityLabel(t("\(i.name)، \(i.amount). دوس لما تجيبها", "\(i.name), \(i.amount). Tap when you get it"))
                }
                ForEach(0..<max(0, 4 - data.items.count), id: \.self) { _ in Color.clear.frame(maxWidth: .infinity) }
            }.frame(maxHeight: .infinity)
        }
    }

    private var rows: some View {
        VStack(spacing: 9) {
            if data.bills.isEmpty { done(t("مفيش فواتير جاية", "No bills coming up")) }
            ForEach(data.bills.prefix(2)) { b in
                HStack(spacing: 10) {
                    tile("bill-" + b.kind, 40)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(b.title).bold(14).foregroundColor(Ink.main)
                        Text([b.whenText, b.amount].filter { !$0.isEmpty }.joined(separator: t("، ", ", "))).plain(12).foregroundColor(b.late ? Ink.red : b.soon ? Ink.main : Ink.sub)
                    }.lineLimit(1)
                    Spacer(minLength: 0)
                    Link(destination: b.mine ? HomeLink.url(data, tab: "bills", start: "pay", bill: b.id) : HomeLink.url(data, tab: "bills")) { pill(b.mine ? t("دفعتها", "I paid") : t("افتح", "Open"), lime: b.mine) }
                }
            }
        }
    }

    private func done(_ text: String) -> some View {
        HStack(spacing: 12) {
            Image(systemName: "checkmark").font(.system(size: 17, weight: .bold)).foregroundColor(Ink.forest).frame(width: 44, height: 44).background(Ink.lime, in: Circle())
            Text(text).bold(15).foregroundColor(Ink.main)
        }.frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func pill(_ text: String, lime: Bool) -> some View {
        Text(text).bold(12.5).foregroundColor(lime ? Ink.forest : Ink.main).lineLimit(1).padding(.horizontal, 14).frame(height: 34).background(lime ? Ink.lime : Ink.soft, in: Capsule())
    }

    private func gradient(_ key: String) -> LinearGradient {
        let c = Color(hex: art.tints[key] ?? "#E2AE6C")
        return LinearGradient(colors: [c.opacity(0.3), c.opacity(0.14)], startPoint: .topLeading, endPoint: .bottomTrailing)
    }
    private func tile(_ key: String, _ s: CGFloat) -> some View { picture(key, s * 0.7).frame(width: s, height: s).background(gradient(key), in: RoundedRectangle(cornerRadius: s * 0.34)) }
    @ViewBuilder private func picture(_ key: String, _ s: CGFloat) -> some View {
        // pictures are never mirrored in Arabic
        if let i = art.picture(key) ?? art.picture("placeholder") { Image(uiImage: i).resizable().scaledToFit().frame(width: s, height: s).environment(\.layoutDirection, .leftToRight) } else { Color.clear.frame(width: s, height: s) }
    }
}
