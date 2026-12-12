/**
 * PushChannels — notification channel(s) for Android 8+. One channel for group activity
 * (new expenses, settlements, reminders, due dates). Created at app start; safe to call repeatedly.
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

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val name = if (context.resources.configuration.locales[0].language == "ar") "حركة الجروبات" else "Group activity"
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(ACTIVITY, name, NotificationManager.IMPORTANCE_DEFAULT))
    }
}
