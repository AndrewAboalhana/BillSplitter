/**
 * PlatformApps.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import platform.Foundation.NSURL
import platform.UIKit.UIApplication

// Blind-written Kotlin/Native (no Mac here): verify on a real build, see TASKS.md.
actual class PlatformApps {
    actual fun openInstapay() {
        val url = NSURL.URLWithString("https://apps.apple.com/app/id1592108795") ?: return
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
