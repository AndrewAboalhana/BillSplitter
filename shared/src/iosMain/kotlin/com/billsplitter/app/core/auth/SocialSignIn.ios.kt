/**
 * iOS SocialSignIn — delegates to handlers the Swift shell registers in [IosSocialBridge]:
 * Google (GoogleSignIn SDK) and Apple (ASAuthorizationController). Each handler gets a raw-nonce SHA-256 hex
 * to put in its request and calls back with (idToken, name, error). Until the shell registers them, both
 * buttons stay hidden. Wiring steps: docs/IOS-PENDING.md.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.random.Random

/** Set from Swift at launch. Handler: (hashedNonce, callback(idToken?, name?, errorOrNullOrCancelled?)). */
object IosSocialBridge {
    var google: ((String, (String?, String?, String?) -> Unit) -> Unit)? = null
    var apple: ((String, (String?, String?, String?) -> Unit) -> Unit)? = null
    /** Swift supplies SHA-256 hex (CryptoKit) so Kotlin/Native needs no crypto dependency. */
    var sha256Hex: ((String) -> String)? = null
}

@Composable
actual fun rememberSocialSignIn(): SocialSignIn = remember { IosSocialSignIn() }

private class IosSocialSignIn : SocialSignIn {
    override val googleAvailable: Boolean get() = IosSocialBridge.google != null && IosSocialBridge.sha256Hex != null
    override val appleAvailable: Boolean get() = IosSocialBridge.apple != null && IosSocialBridge.sha256Hex != null

    override suspend fun signIn(provider: SocialProvider): Result<SocialToken> {
        val handler = (if (provider == SocialProvider.Google) IosSocialBridge.google else IosSocialBridge.apple)
            ?: return Result.failure(IllegalStateException("unavailable"))
        val hash = IosSocialBridge.sha256Hex ?: return Result.failure(IllegalStateException("unavailable"))
        val rawNonce = (1..32).map { "0123456789abcdef"[Random.nextInt(16)] }.joinToString("")
        return suspendCancellableCoroutine { cont ->
            handler(hash(rawNonce)) { token, name, error ->
                cont.resume(
                    when {
                        token != null -> Result.success(SocialToken(token, rawNonce, name))
                        error == "cancelled" -> Result.failure(SocialCancelled())
                        else -> Result.failure(IllegalStateException(error ?: "failed"))
                    },
                )
            }
        }
    }
}
