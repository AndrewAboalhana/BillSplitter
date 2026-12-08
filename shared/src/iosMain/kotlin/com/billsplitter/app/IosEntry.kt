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
    startKoin { installAppModules(BackendConfig(supabaseUrl, supabaseAnonKey)) }
}

fun MainViewController(): UIViewController = ComposeUIViewController { AppRoot() }

/** Swift: .onOpenURL { IosEntryKt.handleDeepLink(url: $0.absoluteString) } for billsplitter://join/CODE links. */
fun handleDeepLink(url: String) {
    KoinPlatform.getKoin().get<PendingInvite>().handleLink(url)
}
