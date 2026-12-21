/**
 * IosPushTokenSource — FCM token on iOS through [IosPushBridge], which the Swift shell (PushBridge.swift) fills.
 * Asking for the token also asks the user for notification permission (only once the user is signed in,
 * via PushRegistrar). Denied / no Firebase config → null, and the in-app feed keeps working.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.push

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Swift → Kotlin: the FCM token, or null when push isn't possible (denied, no config, error). */
interface IosTokenCallback { fun onToken(token: String?) }

/** Implemented in Swift: asks permission, registers with APNs, returns the FCM token. */
interface IosPushHandler { fun requestToken(callback: IosTokenCallback) }

/** Set from Swift at launch: IosPushBridge.shared.handler = PushBridge.shared */
object IosPushBridge { var handler: IosPushHandler? = null }

object IosPushTokenSource : PushTokenSource {
    override val platform: String = "ios"
    override suspend fun token(): String? {
        val handler = IosPushBridge.handler ?: return null
        return suspendCancellableCoroutine { cont ->
            handler.requestToken(object : IosTokenCallback {
                override fun onToken(token: String?) { if (cont.isActive) cont.resume(token?.takeIf { it.isNotBlank() }) }
            })
        }
    }
}
