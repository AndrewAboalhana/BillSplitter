/**
 * iOS SocialSignIn — delegates to a handler the Swift shell registers in [IosSocialBridge] (SocialBridge.swift):
 * Google (GoogleSignIn SDK) and Apple (ASAuthorizationController). Kotlin makes a random raw nonce, Swift hashes it
 * (CryptoKit SHA-256) and puts the hash in the provider request; the ID token + raw nonce go to Supabase
 * (grant_type=id_token). A button shows only when the shell says that provider is available.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.random.Random

/** Swift → Kotlin: exactly one of [idToken] / [error] is set; error "cancelled" = user closed the sheet. */
interface IosSocialCallback { fun onResult(idToken: String?, name: String?, error: String?) }

/** Implemented in Swift. [provider] = "google" | "apple". */
interface IosSocialHandler {
    fun isAvailable(provider: String): Boolean
    fun sha256Hex(text: String): String
    fun signIn(provider: String, hashedNonce: String, callback: IosSocialCallback)
    /** Apple sheet again; [callback] gets the single-use authorization code as idToken. */
    fun appleAuthorizationCode(callback: IosSocialCallback)
}

/** Set from Swift at launch: IosSocialBridge.shared.handler = SocialBridge() */
object IosSocialBridge { var handler: IosSocialHandler? = null }

@Composable
actual fun rememberSocialSignIn(): SocialSignIn = remember { IosSocialSignIn() }

private class IosSocialSignIn : SocialSignIn {
    override val googleAvailable: Boolean get() = IosSocialBridge.handler?.isAvailable(SocialProvider.Google.key) == true
    override val appleAvailable: Boolean get() = IosSocialBridge.handler?.isAvailable(SocialProvider.Apple.key) == true

    override suspend fun signIn(provider: SocialProvider): Result<SocialToken> {
        val handler = IosSocialBridge.handler?.takeIf { it.isAvailable(provider.key) }
            ?: return Result.failure(IllegalStateException("unavailable"))
        val rawNonce = (1..32).map { "0123456789abcdef"[Random.nextInt(16)] }.joinToString("")
        return suspendCancellableCoroutine { cont ->
            handler.signIn(provider.key, handler.sha256Hex(rawNonce), object : IosSocialCallback {
                override fun onResult(idToken: String?, name: String?, error: String?) {
                    if (!cont.isActive) return
                    cont.resume(
                        when {
                            // GoogleSignIn iOS puts no nonce in its token, so none is sent to Supabase for Google.
                            idToken != null -> Result.success(SocialToken(idToken, if (provider == SocialProvider.Google) null else rawNonce, name))
                            error == "cancelled" -> Result.failure(SocialCancelled())
                            else -> Result.failure(IllegalStateException(error ?: "failed"))
                        },
                    )
                }
            })
        }
    }
}

/** Used by account deletion only (see [AppleAuthCode]). */
object IosAppleAuthCode : AppleAuthCode {
    override val available: Boolean get() = IosSocialBridge.handler?.isAvailable(SocialProvider.Apple.key) == true

    override suspend fun request(): String {
        val handler = IosSocialBridge.handler ?: error("unavailable")
        return suspendCancellableCoroutine<Result<String>> { cont ->
            handler.appleAuthorizationCode(object : IosSocialCallback {
                override fun onResult(idToken: String?, name: String?, error: String?) {
                    if (!cont.isActive) return
                    cont.resume(if (idToken != null) Result.success(idToken) else Result.failure(if (error == "cancelled") SocialCancelled() else IllegalStateException(error ?: "failed")))
                }
            })
        }.getOrThrow()
    }
}
