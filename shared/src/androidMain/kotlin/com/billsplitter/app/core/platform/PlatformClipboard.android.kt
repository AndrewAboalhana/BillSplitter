package com.billsplitter.app.core.platform

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

actual class PlatformClipboard(private val context: Context) {
    actual fun copyText(text: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("text", text))
    }
}
