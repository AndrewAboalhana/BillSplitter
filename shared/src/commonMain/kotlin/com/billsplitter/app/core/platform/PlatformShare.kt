/**
 * PlatformShare
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** Opens the system share sheet. Android: ACTION_SEND. iOS: UIActivityViewController. */
expect class PlatformShare {
    fun shareText(text: String)

    /** Shares a PNG (e.g. the themed receipt) with an optional text. Android uses a FileProvider URI from the cache dir. */
    fun shareImage(png: ByteArray, text: String)
}
