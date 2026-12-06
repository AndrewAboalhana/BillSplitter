import SwiftUI
import Shared

@main
struct iOSApp: App {
    init() {
        // Public Supabase values injected through Config.xcconfig / Secrets.xcconfig -> Info.plist.
        let host = Bundle.main.object(forInfoDictionaryKey: "SupabaseHost") as? String ?? ""
        let anonKey = Bundle.main.object(forInfoDictionaryKey: "SupabaseAnonKey") as? String ?? ""
        IosEntryKt.startKoinForIos(
            supabaseUrl: host.isEmpty ? "" : "https://\(host)",
            supabaseAnonKey: anonKey
        )
    }

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
                .background(Color(red: 0.055, green: 0.078, blue: 0.071))
                // Invite links: billsplitter://join/CODE
                .onOpenURL { url in IosEntryKt.handleDeepLink(url: url.absoluteString) }
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosEntryKt.MainViewController()
    }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
