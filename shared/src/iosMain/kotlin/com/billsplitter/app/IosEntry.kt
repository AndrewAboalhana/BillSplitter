package com.billsplitter.app

import androidx.compose.ui.window.ComposeUIViewController
import com.billsplitter.app.di.installAppModules
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

/** Swift: IosEntryKt.startKoinForIos() once at launch, then IosEntryKt.MainViewController(). */
fun startKoinForIos() {
    startKoin { installAppModules() }
}

fun MainViewController(): UIViewController = ComposeUIViewController { AppRoot() }
