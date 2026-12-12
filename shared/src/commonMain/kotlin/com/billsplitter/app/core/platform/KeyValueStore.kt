/**
 * KeyValueStore
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** Tiny persistent key-value store. Android: SharedPreferences. iOS: NSUserDefaults. */
expect class KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
}
