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
        if (savedInstanceState == null) handleInviteIntent(intent)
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
    }
}
