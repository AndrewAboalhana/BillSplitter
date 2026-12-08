/**
 * KeyValueStore.android
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import android.content.Context

actual class KeyValueStore(context: Context) {
    private val prefs = context.getSharedPreferences("bill_splitter", Context.MODE_PRIVATE)
    actual fun getString(key: String): String? = prefs.getString(key, null)
    actual fun putString(key: String, value: String) { prefs.edit().putString(key, value).apply() }
    actual fun remove(key: String) { prefs.edit().remove(key).apply() }
}
