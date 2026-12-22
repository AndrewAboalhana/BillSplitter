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
fun startAppKoin(
    app: Application, supabaseUrl: String, supabaseAnonKey: String,
    googleWebClientId: String = "",
    /** FCM lives in :androidApp; it hands its token source in here. */
    pushTokenSource: com.billsplitter.app.core.push.PushTokenSource? = null,
    versionCode: Int = Int.MAX_VALUE,
    versionName: String = "",
    playCloudProject: Long = 0L,
) {
    startKoin {
        androidContext(app)
        installAppModules(BackendConfig(supabaseUrl, supabaseAnonKey, googleWebClientId, playCloudProject), com.billsplitter.app.core.app.AppInfo("android", versionCode, versionName))
        if (pushTokenSource != null) modules(org.koin.dsl.module { single<com.billsplitter.app.core.push.PushTokenSource> { pushTokenSource } })
    }
}

/** Called from the :androidApp MainActivity. */
fun ComponentActivity.setAppContent() {
    enableEdgeToEdge()
    setContent { AppRoot() }
}

/** Call from MainActivity.onNewIntent as well: an invite link opened while the app is already running. */
/** Push tap: FCM puts the message data (group_id) into the launch intent extras. */
fun handlePushIntent(intent: Intent?) {
    val pending = GlobalContext.get().get<com.billsplitter.app.core.deeplink.PendingGroupOpen>()
    pending.offerRoute(intent?.getStringExtra("route"))
    val id = intent?.getStringExtra("group_id") ?: return
    pending.offer(id)
}

fun handleInviteIntent(intent: Intent?) {
    val url = intent?.dataString ?: return
    GlobalContext.get().get<PendingInvite>().handleLink(url)
}
