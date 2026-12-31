/**
 * HomeActionReceiver — a button on a «بيتنا» notification («هجيبها», «مش هقدر», «أنا هدفعها»...), done without opening the app.
 * Success clears the notification; a refusal ("someone already took it") replaces its text.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.push

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.feature.household.domain.usecase.HandleHomeActionUseCase
import com.billsplitter.app.feature.household.domain.usecase.HomeAction
import com.billsplitter.app.feature.household.domain.usecase.HomeActionTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.koin.java.KoinJavaComponent

class HomeActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = HomeAction.entries.firstOrNull { it.key == intent.getStringExtra(ACTION) } ?: return
        val tag = intent.getStringExtra(TAG)
        fun text(k: String) = intent.getStringExtra(k)?.takeIf { it.isNotEmpty() }
        val keys = text("keys")?.let { runCatching { JSONArray(it).let { a -> List(a.length()) { i -> a.getString(i) } } }.getOrNull() }.orEmpty()
        val target = HomeActionTarget(text("group_id"), text("item_id"), text("bill_id"), text("cycle")?.toIntOrNull(), keys)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Android gives a receiver about 10 seconds.
                val result = withTimeoutOrNull(9_000) { KoinJavaComponent.get<HandleHomeActionUseCase>(HandleHomeActionUseCase::class.java)(action, target) }
                val manager = NotificationManagerCompat.from(context)
                if (result?.isSuccess == true) manager.cancel(tag, 0)
                else runCatching {
                    val why = (result?.exceptionOrNull() ?: com.billsplitter.app.core.backend.BackendException("network")).toUserMessage()
                    manager.notify(tag, 0, NotificationCompat.Builder(context, PushChannels.QUIET).setSmallIcon(context.applicationInfo.icon).setContentTitle(why).setAutoCancel(true).build())
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "home_action"
        const val TAG = "home_tag"
        val KEYS = listOf("group_id", "item_id", "bill_id", "cycle", "keys")
    }
}
