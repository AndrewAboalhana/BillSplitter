/**
 * HardwareId.ios
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

import platform.UIKit.UIDevice

actual class HardwareId {
    // Survives data clears; only changes when every app from this vendor is removed. Blind-written (no Mac here).
    actual fun value(): String? = UIDevice.currentDevice.identifierForVendor?.UUIDString
}
