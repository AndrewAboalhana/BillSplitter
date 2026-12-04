package com.billsplitter.app

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.billsplitter.app.di.installAppModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

/** Called from the :androidApp Application. Keeps all Compose/Koin deps inside :shared. */
fun startAppKoin(app: Application) {
    startKoin {
        androidContext(app)
        installAppModules()
    }
}

/** Called from the :androidApp MainActivity. */
fun ComponentActivity.setAppContent() {
    enableEdgeToEdge()
    setContent { AppRoot() }
}
