/**
 * BillSplitterApp
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app

import android.app.Application
import com.billsplitter.app.android.BuildConfig

class BillSplitterApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startAppKoin(this, BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY, BuildConfig.GOOGLE_WEB_CLIENT_ID, com.billsplitter.app.push.FcmTokenSource(), BuildConfig.VERSION_CODE, BuildConfig.VERSION_NAME)
        com.billsplitter.app.push.PushChannels.create(this)
    }
}
