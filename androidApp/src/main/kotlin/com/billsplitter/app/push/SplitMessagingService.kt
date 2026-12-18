/**
 * SplitMessagingService — FCM entry point.
 *
 * - onNewToken: re-registers the token for the signed-in user (PushRegistrar).
 * - onMessageReceived: FCM only auto-shows notification messages while the app is in the background;
 *   in the foreground we post it ourselves on the "split_activity" channel. Tap opens MainActivity.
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
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.koin.java.KoinJavaComponent

class SplitMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        runCatching { KoinJavaComponent.get<PushRegistrar>(PushRegistrar::class.java).onNewToken(token) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("group_id", message.data["group_id"]).putExtra("route", message.data["route"]),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(this, PushChannels.ACTIVITY)
            .setSmallIcon(applicationInfo.icon)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        runCatching { NotificationManagerCompat.from(this).notify(message.messageId.hashCode(), notification) } // no permission → silently skipped
    }
}
