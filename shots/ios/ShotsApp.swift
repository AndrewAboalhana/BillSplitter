import SwiftUI
import UIKit
@main struct ShotsApp: App { var body: some Scene { WindowGroup { Text("x").task { await shoot() } } } }
@MainActor func shoot() async {
    let out = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
    let tints = try! JSONDecoder().decode([String: String].self, from: Data(contentsOf: Bundle.main.url(forResource: "tints", withExtension: "json")!))
    let art = HomeArt(picture: { UIImage(named: $0 + ".png") }, tints: tints)
    for ar in [true, false] { for dark in [false, true] {
        func n(_ a: String, _ e: String) -> String { ar ? a : e }
        let items = [HomeWidgetData.Item(id: "1", key: "baladi-bread", name: "x", amount: n("10 أرغفة", "10 loaves")), .init(id: "2", key: "tomatoes", name: "x", amount: n("كيلو ونص", "1½ kg")), .init(id: "3", key: "eggs", name: "x", amount: n("كرتونة", "1 tray")), .init(id: "4", key: "roumy-cheese", name: "x", amount: n("ربع كيلو", "¼ kg"))]
        let bills = [HomeWidgetData.Bill(id: "1", kind: "elec", title: n("الكهربا", "Electricity"), whenText: n("بكرة", "Tomorrow"), soon: true, late: false, amount: n("560 ج.م", "560 EGP"), people: n("إنت أو كريم", "You or Karim"), mine: true), .init(id: "2", kind: "net", title: n("النت", "Internet"), whenText: n("بعد يومين", "In 2 days"), soon: false, late: false, amount: n("420 ج.م", "420 EGP"), people: n("على كريم", "Karim"), mine: false)]
        var d = HomeWidgetData(); d.groupId = "g"; d.name = n("بيتنا", "Our home"); d.rtl = ar; d.shoppingOn = true; d.billsOn = true; d.listLine = n("بيتنا، فاضل 6 حاجات", "Our home, 6 things left"); d.count = 6; d.items = items; d.bills = bills; d.billsLine = n("فاضل 3,280 ج.م الشهر ده", "3,280 EGP left this month")
        var trip = d; trip.trip = n("كريم بيشتري دلوقتي", "Karim is shopping now"); trip.tripHint = n("لو ناقصك حاجة ضيفها", "Add anything you need")
        var none = d; none.items = []; none.count = 0; none.listLine = none.name; none.bills = []; var fresh = HomeWidgetData(); fresh.rtl = ar
        let S = CGSize(width: 170, height: 170), M = CGSize(width: 364, height: 170), L = CGSize(width: 364, height: 382)
        let all: [(String, HomeKind, HomeSize, HomeWidgetData, CGSize)] = [("i1", .shopping, .medium, d, M), ("i2", .shopping, .small, d, S), ("i3", .bills, .medium, d, M), ("i4", .bills, .small, d, S), ("i5", .home, .large, trip, L), ("i6", .shopping, .medium, none, M), ("i7", .shopping, .medium, fresh, M), ("i8", .shopping, .circle, d, CGSize(width: 76, height: 76)), ("i9", .bills, .strip, d, CGSize(width: 172, height: 76))]
        for (name, kind, size, data, box) in all {
            let lock = size == .circle || size == .strip
            let v = HomeWidgetView(kind: kind, size: size, data: data, art: art).padding(lock ? 6 : 16).frame(width: box.width, height: box.height)
                .background(lock ? Color.gray : Color("WidgetCard")).clipShape(RoundedRectangle(cornerRadius: 24)).environment(\.colorScheme, dark ? .dark : .light)
            // hosted in a real view: ImageRenderer can't draw buttons and links
            let h = UIHostingController(rootView: v); h.overrideUserInterfaceStyle = dark ? .dark : .light; h.view.backgroundColor = .clear
            let w = UIApplication.shared.connectedScenes.compactMap { ($0 as? UIWindowScene)?.windows.first }.first!
            h.view.frame = CGRect(origin: .init(x: 0, y: 80), size: box); h.safeAreaRegions = []; w.addSubview(h.view); h.view.layoutIfNeeded()
            try? await Task.sleep(nanoseconds: 150_000_000)
            let f = UIGraphicsImageRendererFormat(); f.scale = 3; f.opaque = false
            let img = UIGraphicsImageRenderer(size: box, format: f).image { _ in h.view.drawHierarchy(in: CGRect(origin: .zero, size: box), afterScreenUpdates: true) }
            try? img.pngData()?.write(to: out.appendingPathComponent("\(ar ? "ar" : "en")-\(dark ? "dark" : "light")-\(name).png")); h.view.removeFromSuperview()
        }
    } }
    try? Data().write(to: out.appendingPathComponent("done"))
}
