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
    startKoin { installAppModules(BackendConfig(supabaseUrl, supabaseAnonKey), com.billsplitter.app.core.app.AppInfo("ios", code, name)) }
}

fun MainViewController(): UIViewController = ComposeUIViewController { AppRoot() }

/** Swift: .onOpenURL { IosEntryKt.handleDeepLink(url: $0.absoluteString) } for billsplitter://join/CODE links. */
fun handleDeepLink(url: String) {
    KoinPlatform.getKoin().get<PendingInvite>().handleLink(url)
}
