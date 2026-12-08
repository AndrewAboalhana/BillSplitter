/**
 * AndroidEntry
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app

import android.app.Application
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.billsplitter.app.core.backend.BackendConfig
import com.billsplitter.app.core.deeplink.PendingInvite
import com.billsplitter.app.di.installAppModules
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/** Called from the :androidApp Application. Keeps all Compose/Koin deps inside :shared. */
fun startAppKoin(app: Application, supabaseUrl: String, supabaseAnonKey: String) {
    startKoin {
        androidContext(app)
        installAppModules(BackendConfig(supabaseUrl, supabaseAnonKey))
    }
}

/** Called from the :androidApp MainActivity. */
fun ComponentActivity.setAppContent() {
    enableEdgeToEdge()
    setContent { AppRoot() }
}

/** Call from MainActivity.onNewIntent as well: an invite link opened while the app is already running. */
fun handleInviteIntent(intent: Intent?) {
    val url = intent?.dataString ?: return
    GlobalContext.get().get<PendingInvite>().handleLink(url)
}
