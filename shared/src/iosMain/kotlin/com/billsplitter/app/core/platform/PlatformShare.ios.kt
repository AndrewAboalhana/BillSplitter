/**
 * PlatformShare.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.create
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIImage

// Blind-written Kotlin/Native (no Mac here): verify on a real build, see TASKS.md.
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual class PlatformShare {
    actual fun shareText(text: String) = present(listOf(text))

    actual fun shareImage(png: ByteArray, text: String) {
        if (png.isEmpty()) { shareText(text); return }
        val data = png.usePinned { NSData.create(bytes = it.addressOf(0), length = png.size.toULong()) }
        val image = UIImage.imageWithData(data)
        present(listOfNotNull(image, text.takeIf { it.isNotBlank() }))
    }

    private fun present(items: List<Any>) {
        val controller = UIActivityViewController(activityItems = items, applicationActivities = null)
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        top?.presentViewController(controller, animated = true, completion = null)
    }
}
