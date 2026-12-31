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
    /** The Home Screen widgets live in :androidApp too. */
    homeWidgets: com.billsplitter.app.feature.household.domain.HomeWidgets? = null,
) {
    startKoin {
        androidContext(app)
        installAppModules(BackendConfig(supabaseUrl, supabaseAnonKey, googleWebClientId, playCloudProject), com.billsplitter.app.core.app.AppInfo("android", versionCode, versionName))
        if (pushTokenSource != null) modules(org.koin.dsl.module { single<com.billsplitter.app.core.push.PushTokenSource> { pushTokenSource } })
        if (homeWidgets != null) modules(org.koin.dsl.module { single<com.billsplitter.app.feature.household.domain.HomeWidgets> { homeWidgets } })
    }
    // Notifications and widgets speak the app's language even when no screen was opened yet.
    GlobalContext.get().get<com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase>()()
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
    val home = GlobalContext.get().get<com.billsplitter.app.feature.household.domain.HomeSession>()
    when (intent?.getStringExtra("home_start")) {
        "write" -> home.start.value = com.billsplitter.app.feature.household.domain.HomeStart.Write
        "list" -> home.start.value = com.billsplitter.app.feature.household.domain.HomeStart.List
        "pay" -> intent.getStringExtra("bill_id")?.let { home.start.value = com.billsplitter.app.feature.household.domain.HomeStart.Pay(it) }
    }
    pending.offerTap(intent?.getStringExtra("group_id"), intent?.getStringExtra("route"))
}

fun handleInviteIntent(intent: Intent?) {
    val url = intent?.dataString ?: return
    GlobalContext.get().get<PendingInvite>().handleLink(url)
}
