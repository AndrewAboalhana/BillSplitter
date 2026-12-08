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
        // Only on a fresh launch: a recreated activity must not replay an old invite link.
        if (savedInstanceState == null) handleInviteIntent(intent)
    }

    /** Invite link tapped while the app is already open (launchMode=singleTask). */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleInviteIntent(intent)
    }
}
