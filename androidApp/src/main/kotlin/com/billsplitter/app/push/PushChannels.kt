/**
 * PushChannels — notification channels for Android 8+. Created at app start; safe to call repeatedly.
 * - activity: group activity, with sound.
 * - urgent: «ضروري» on the shopping list. Drops over any app. Passes Do Not Disturb only if the user allows it in the phone's settings.
 * - quiet: "Mum added 5 things". No sound, no pop-up.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object PushChannels {
    const val ACTIVITY = "split_activity"
    const val URGENT = "split_urgent"
    const val QUIET = "split_quiet"

    /** Server value (data.channel) → channel id. */
    fun idOf(channel: String?): String = when (channel) { "urgent" -> URGENT; "quiet" -> QUIET; else -> ACTIVITY }

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val ar = context.resources.configuration.locales[0].language == "ar"
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(ACTIVITY, if (ar) "حركة الجروبات" else "Group activity", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(URGENT, if (ar) "طلبات ضروري" else "Urgent requests", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(QUIET, if (ar) "تحديثات من غير صوت" else "Silent updates", NotificationManager.IMPORTANCE_LOW),
            ),
        )
    }
}
