/**
 * IosEntry
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app

import androidx.compose.ui.window.ComposeUIViewController
import com.billsplitter.app.core.backend.BackendConfig
import com.billsplitter.app.core.deeplink.PendingInvite
import com.billsplitter.app.di.installAppModules
import org.koin.mp.KoinPlatform
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

/** Swift: IosEntryKt.startKoinForIos(url:anonKey:) once at launch (values from Info.plist), then IosEntryKt.MainViewController(). */
fun startKoinForIos(supabaseUrl: String, supabaseAnonKey: String) {
    // Build number (CFBundleVersion) drives the force-update check.
    val bundle = platform.Foundation.NSBundle.mainBundle
    val code = (bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String)?.toIntOrNull() ?: Int.MAX_VALUE
    val name = (bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String).orEmpty()
    startKoin {
        installAppModules(BackendConfig(supabaseUrl, supabaseAnonKey), com.billsplitter.app.core.app.AppInfo("ios", code, name))
        // iOS push: FCM token from the Swift shell (PushBridge.swift) instead of NoPushTokenSource.
        modules(org.koin.dsl.module { single<com.billsplitter.app.core.push.PushTokenSource> { com.billsplitter.app.core.push.IosPushTokenSource } })
        // The App Group is in Info.plist only when the widget extension is built in (IOS_HOME, iosApp/home-widget.yml).
        val group = bundle.objectForInfoDictionaryKey("HomeAppGroup") as? String
        if (!group.isNullOrBlank()) modules(org.koin.dsl.module { single<com.billsplitter.app.feature.household.domain.HomeWidgets> { com.billsplitter.app.feature.household.IosHomeWidgets(group) } })
    }
    // Notification buttons speak the app's language even when the app was woken in the background.
    KoinPlatform.getKoin().get<com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase>()()
}

/** Swift (MessagingDelegate): FCM rotated the token. */
fun onIosPushToken(token: String) {
    runCatching { KoinPlatform.getKoin().get<com.billsplitter.app.core.push.PushRegistrar>().onNewToken(token) }
}

/** Swift (notification tap): open the group, or a screen for announcements (same data keys as Android). */
fun handlePushTap(groupId: String?, route: String?) {
    val pending = KoinPlatform.getKoin().get<com.billsplitter.app.core.deeplink.PendingGroupOpen>()
    pending.offerTap(groupId, route)
}

fun MainViewController(): UIViewController = ComposeUIViewController { AppRoot() }

/** Swift: .onOpenURL { IosEntryKt.handleDeepLink(url: $0.absoluteString) } for billsplitter://join/CODE links. */
fun handleDeepLink(url: String) {
    if (handleHomeLink(url)) return
    KoinPlatform.getKoin().get<PendingInvite>().handleLink(url)
}
