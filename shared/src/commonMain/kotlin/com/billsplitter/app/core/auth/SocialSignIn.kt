/**
 * SocialSignIn — native Google / Apple sign-in sheet per platform (expect/actual).
 *
 * - Android: Credential Manager + Google ID ([googleAvailable] when a Google web client id is configured).
 *   Apple has no native Android flow, so [appleAvailable] = false there.
 * - iOS: the Swift shell registers handlers in `IosSocialBridge` (GoogleSignIn SDK / ASAuthorization);
 *   until then both are unavailable — see docs/IOS-PENDING.md.
 * The sheet returns an ID token (+ the raw nonce whose SHA-256 went into the request); the app then calls
 * SignInWithProviderUseCase which exchanges it at Supabase (`grant_type=id_token`).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.auth

import androidx.compose.runtime.Composable

enum class SocialProvider(val key: String) { Google("google"), Apple("apple") }

/** [rawNonce] must be sent to Supabase when the provider token carries a hashed nonce. */
data class SocialToken(val idToken: String, val rawNonce: String?, val name: String?)

/** Thrown when the user closes the sheet: the screen stays quiet instead of showing an error. */
class SocialCancelled : Exception("cancelled")

interface SocialSignIn {
    val googleAvailable: Boolean
    val appleAvailable: Boolean
    suspend fun signIn(provider: SocialProvider): Result<SocialToken>
}

@Composable
expect fun rememberSocialSignIn(): SocialSignIn
