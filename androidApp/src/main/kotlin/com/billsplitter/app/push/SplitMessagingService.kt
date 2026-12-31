/**
 * SplitMessagingService — FCM entry point.
 *
 * - onNewToken: re-registers the token for the signed-in user (PushRegistrar).
 * - onMessageReceived: FCM only auto-shows notification messages while the app is in the background;
 *   in the foreground we post it ourselves. Messages with buttons arrive data-only, so we always build those. Tap opens MainActivity.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.push

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.billsplitter.app.MainActivity
import com.billsplitter.app.core.push.PushRegistrar
import com.billsplitter.app.feature.household.domain.usecase.HomeAction
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.koin.java.KoinJavaComponent

class SplitMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        runCatching { KoinJavaComponent.get<PushRegistrar>(PushRegistrar::class.java).onNewToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val title = message.notification?.title ?: data["title"] ?: return
        val body = message.notification?.body ?: data["body"].orEmpty()
        if (data["route"]?.startsWith("home_") == true) runCatching { KoinJavaComponent.get<com.billsplitter.app.feature.household.domain.HomeWidgets>(com.billsplitter.app.feature.household.domain.HomeWidgets::class.java).sync() }
        // A tag replaces the previous notification about the same thing ("Mum needs..." → "Karim is getting it").
        val tag = data["tag"]?.takeIf { it.isNotEmpty() }
        val id = if (tag != null) 0 else message.messageId.hashCode()
        val request = (tag ?: message.messageId.orEmpty()).hashCode()
        val open = PendingIntent.getActivity(
            this, request,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("group_id", data["group_id"]).putExtra("route", data["route"]),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val channel = PushChannels.idOf(data["channel"])
        val builder = NotificationCompat.Builder(this, channel)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            // Android 7: no channels, the priority decides.
            .setPriority(when (channel) { PushChannels.URGENT -> NotificationCompat.PRIORITY_HIGH; PushChannels.QUIET -> NotificationCompat.PRIORITY_LOW; else -> NotificationCompat.PRIORITY_DEFAULT })
            .setContentIntent(open)
        HomeAction.parse(data["actions"]).forEachIndexed { i, action ->
            val press = if (action.opensApp) open else PendingIntent.getBroadcast(
                this, request * 31 + i,
                Intent(this, HomeActionReceiver::class.java).putExtra(HomeActionReceiver.ACTION, action.key).putExtra(HomeActionReceiver.TAG, tag)
                    .apply { for (k in HomeActionReceiver.KEYS) putExtra(k, data[k]) },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.addAction(0, action.label(), press)
        }
        runCatching { NotificationManagerCompat.from(this).notify(tag, id, builder.build()) } // no permission → silently skipped
    }
}
