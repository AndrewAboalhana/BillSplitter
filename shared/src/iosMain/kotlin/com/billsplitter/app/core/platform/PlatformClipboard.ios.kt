/**
 * PlatformClipboard.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import platform.UIKit.UIPasteboard

// Blind-written Kotlin/Native (no Mac here): verify on a real build, see TASKS.md.
actual class PlatformClipboard {
    actual fun copyText(text: String) {
        UIPasteboard.generalPasteboard.string = text
    }
}
