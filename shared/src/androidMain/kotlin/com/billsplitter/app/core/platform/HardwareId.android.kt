/**
 * HardwareId.android
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import android.content.Context
import android.provider.Settings

actual class HardwareId(private val context: Context) {
    // Scoped to app-signing key + user: stable across data clears and reinstalls, reset only by a factory reset.
    actual fun value(): String? = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
    }.getOrNull()?.takeIf { it.isNotBlank() && it != "9774d56d682e549c" } // known-broken emulator id
}
