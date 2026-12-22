import SwiftUI
import GoogleSignIn
import Shared

@main
struct iOSApp: App {
    // APNs callbacks + Firebase start (PushBridge.swift).
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate
    // Kept alive for the whole app: StoreKit listens for transaction updates, Apple sign-in needs a delegate.
    private let billing = StoreKitBridge()
    private let social = SocialBridge()
    private let keychain = KeychainBridge()
    private let deviceCheck = DeviceCheckBridge()

    init() {
        IosBillingBridge.shared.handler = billing
        IosSocialBridge.shared.handler = social
        IosPushBridge.shared.handler = PushBridge.shared
        // Must be set before Koin starts: SessionStore reads the Keychain on creation.
        IosSecurityBridge.shared.keychain = keychain
        IosSecurityBridge.shared.deviceCheck = deviceCheck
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
                .onOpenURL { url in
                    // Google sign-in returns through its reversed-client-id URL scheme.
                    if GIDSignIn.sharedInstance.handle(url) { return }
                    IosEntryKt.handleDeepLink(url: url.absoluteString)
                }
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        IosEntryKt.MainViewController()
    }
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
