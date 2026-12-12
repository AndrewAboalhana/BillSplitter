/**
 * HardwareId
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/**
 * An id that survives "clear app data" (Android: ANDROID_ID, iOS: identifierForVendor), so wiping the app
 * can't be used to reset the daily scan limit. Null when the platform can't provide one.
 */
expect class HardwareId {
    fun value(): String?
}
