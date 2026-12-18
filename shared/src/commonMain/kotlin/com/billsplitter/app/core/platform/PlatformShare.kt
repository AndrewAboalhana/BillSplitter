/**
 * PlatformShare
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.platform

/** Opens the system share sheet with plain text (invite links). Android: ACTION_SEND. iOS: UIActivityViewController. */
expect class PlatformShare {
    fun shareText(text: String)
}
