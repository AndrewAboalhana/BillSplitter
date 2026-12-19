/**
 * MainActivity
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setAppContent()
        com.billsplitter.app.core.platform.CurrentActivity.set(this)
        // Only on a fresh launch: a recreated activity must not replay an old invite link.
        if (savedInstanceState == null) { handleInviteIntent(intent); handlePushIntent(intent) }
        // Android 13+: ask once for notification permission (group activity pushes).
        if (savedInstanceState == null && android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 41)
    }

    override fun onDestroy() {
        com.billsplitter.app.core.platform.CurrentActivity.set(null)
        super.onDestroy()
    }

    /** Invite link tapped while the app is already open (launchMode=singleTask). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInviteIntent(intent)
        handlePushIntent(intent)
    }
}
