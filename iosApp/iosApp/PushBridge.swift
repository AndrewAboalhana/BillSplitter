// PushBridge — push notifications on iOS through Firebase Cloud Messaging (Created by Andrew Abo Alhana — AA).
// - Firebase starts only when GoogleService-Info.plist is in the bundle (CI writes it from a secret).
// - Kotlin asks for the token after sign-in: we ask permission, register with APNs, hand APNs to FCM, return the FCM token.
// - Foreground pushes still show a banner; a tap opens the group / screen (data keys group_id, route — same as Android).
import Foundation
import UIKit
import UserNotifications
import FirebaseCore
import FirebaseMessaging
import Shared

final class PushBridge: NSObject, IosPushHandler, UNUserNotificationCenterDelegate, MessagingDelegate {
    static let shared = PushBridge()
    private(set) var configured = false
    private var waiting: [IosTokenCallback] = []

    func configure() {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else { return }
        FirebaseApp.configure()
        Messaging.messaging().delegate = self
        UNUserNotificationCenter.current().delegate = self
        configured = true
    }

    /// Buttons on «بيتنا» notifications. The category name is the server's action list with "_" (push.ts).
    func registerHomeActions() {
        let categories = IosHomeEntryKt.homeActionGroups().map { group -> UNNotificationCategory in
            let keys = group.split(separator: ",").map(String.init)
            let actions = keys.map { UNNotificationAction(identifier: $0, title: IosHomeEntryKt.homeActionLabel(key: $0), options: IosHomeEntryKt.homeActionOpensApp(key: $0) ? [.foreground] : [.authenticationRequired]) }
            return UNNotificationCategory(identifier: keys.joined(separator: "_"), actions: actions, intentIdentifiers: [])
        }
        UNUserNotificationCenter.current().setNotificationCategories(Set(categories))
    }

    /// Done without opening the app. If it can't be done ("someone already took it"), the reason comes back as a quiet notification.
    private func runHomeAction(_ key: String, _ info: [AnyHashable: Any], _ done: @escaping () -> Void) {
        func s(_ k: String) -> String? { info[k] as? String }
        IosHomeEntryKt.handleHomeAction(key: key, groupId: s("group_id"), itemId: s("item_id"), billId: s("bill_id"), cycle: s("cycle"), keys: s("keys"), callback: ActionResult { why in
            guard let why else { done(); return }
            let c = UNMutableNotificationContent(); c.title = why; c.userInfo = info
            UNUserNotificationCenter.current().add(UNNotificationRequest(identifier: "home-action", content: c, trigger: nil)) { _ in DispatchQueue.main.async(execute: done) }
        })
    }

    // MARK: IosPushHandler
    func requestToken(callback: IosTokenCallback) {
        guard configured else { callback.onToken(token: nil); return }
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { granted, _ in
            guard granted else { callback.onToken(token: nil); return }
            DispatchQueue.main.async {
                self.waiting.append(callback)
                UIApplication.shared.registerForRemoteNotifications()
                // Already registered before (APNs token set): FCM can answer right away.
                if Messaging.messaging().apnsToken != nil { self.fetchFcmToken() }
            }
        }
    }

    // MARK: APNs (called from AppDelegate)
    func didRegister(deviceToken: Data) {
        Messaging.messaging().apnsToken = deviceToken
        fetchFcmToken()
    }

    func didFailToRegister() {
        let cbs = waiting; waiting.removeAll()
        cbs.forEach { $0.onToken(token: nil) }
    }

    private func fetchFcmToken() {
        Messaging.messaging().token { token, _ in
            DispatchQueue.main.async {
                let cbs = self.waiting; self.waiting.removeAll()
                cbs.forEach { $0.onToken(token: token) }
            }
        }
    }

    // MARK: MessagingDelegate
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        if let t = fcmToken { IosEntryKt.onIosPushToken(token: t) }
    }

    // MARK: UNUserNotificationCenterDelegate
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification,
                                withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void) {
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse,
                                withCompletionHandler completionHandler: @escaping () -> Void) {
        let info = response.notification.request.content.userInfo
        let key = response.actionIdentifier
        if key == UNNotificationDismissActionIdentifier { completionHandler(); return }
        if key != UNNotificationDefaultActionIdentifier && !IosHomeEntryKt.homeActionOpensApp(key: key) { runHomeAction(key, info, completionHandler); return }
        let group = (info["group_id"] as? String).flatMap { $0.isEmpty ? nil : $0 }
        let route = (info["route"] as? String).flatMap { $0.isEmpty ? nil : $0 }
        IosEntryKt.handlePushTap(groupId: group, route: route)
        completionHandler()
    }
}

/// Kotlin → Swift, once.
private final class ActionResult: NSObject, IosActionCallback {
    private let run: (String?) -> Void
    init(_ run: @escaping (String?) -> Void) { self.run = run }
    func onResult(error: String?) { run(error) }
}

final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(_ application: UIApplication, didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil) -> Bool {
        PushBridge.shared.configure()
        return true
    }

    func application(_ application: UIApplication, didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
        PushBridge.shared.didRegister(deviceToken: deviceToken)
    }

    /// A «بيتنا» push also wakes the app for a moment, so the widget is right before anyone looks at it.
    func application(_ application: UIApplication, didReceiveRemoteNotification userInfo: [AnyHashable: Any], fetchCompletionHandler done: @escaping (UIBackgroundFetchResult) -> Void) {
        guard (userInfo["route"] as? String)?.hasPrefix("home_") == true else { done(.noData); return }
        IosHomeEntryKt.refreshHomeWidgets(done: Done { done(.newData) })
    }

    func application(_ application: UIApplication, didFailToRegisterForRemoteNotificationsWithError error: Error) {
        PushBridge.shared.didFailToRegister()
    }
}
