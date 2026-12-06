package com.billsplitter.app.core.platform

import android.app.Activity
import java.lang.ref.WeakReference

/** Billing needs the foreground Activity to open the purchase sheet. Set by MainActivity. */
object CurrentActivity {
    private var ref: WeakReference<Activity>? = null
    fun set(activity: Activity?) { ref = activity?.let { WeakReference(it) } }
    fun get(): Activity? = ref?.get()
}
