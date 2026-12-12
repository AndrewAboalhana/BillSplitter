/**
 * PlatformApps
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/**
 * Opens the InstaPay Egypt app. Android: launch intent for com.egyptianbanks.instapay, else its Play Store page.
 * iOS: no known URL scheme, so it opens the App Store page (id1592108795), which has an Open button once installed.
 * InstaPay has no public deep link that prefills the amount, so callers copy the address first.
 */
expect class PlatformApps {
    fun openInstapay()
}
