/**
 * PlatformShare.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

// Blind-written Kotlin/Native (no Mac here): verify on a real build, see TASKS.md.
actual class PlatformShare {
    actual fun shareText(text: String) {
        val controller = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        top?.presentViewController(controller, animated = true, completion = null)
    }
}
