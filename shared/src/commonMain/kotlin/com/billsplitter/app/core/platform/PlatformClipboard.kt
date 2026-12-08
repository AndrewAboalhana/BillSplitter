/**
 * PlatformClipboard
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** Copies plain text to the system clipboard (InstaPay address). Android: ClipboardManager. iOS: UIPasteboard. */
expect class PlatformClipboard {
    fun copyText(text: String)
}
