/**
 * Android SocialSignIn — Google via Credential Manager ("Sign in with Google" button flow), with a hashed nonce.
 * Needs the Google OAuth *Web* client id (BackendConfig.googleWebClientId) and an Android OAuth client for this
 * package + signing SHA-1 in the same Google Cloud project. Apple isn't offered on Android.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.auth

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.billsplitter.app.core.backend.BackendConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.koin.compose.koinInject
import java.security.MessageDigest
import java.security.SecureRandom

@Composable
actual fun rememberSocialSignIn(): SocialSignIn {
    val context = LocalContext.current
    val config = koinInject<BackendConfig>()
    return remember(context, config) { AndroidSocialSignIn(context, config.googleWebClientId) }
}

private class AndroidSocialSignIn(private val context: Context, private val webClientId: String) : SocialSignIn {
    override val googleAvailable: Boolean = webClientId.isNotBlank()
    override val appleAvailable: Boolean = false

    override suspend fun signIn(provider: SocialProvider): Result<SocialToken> = runCatching {
        check(provider == SocialProvider.Google && googleAvailable) { "unavailable" }
        val rawNonce = ByteArray(24).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val hashed = MessageDigest.getInstance("SHA-256").digest(rawNonce.toByteArray()).joinToString("") { "%02x".format(it) }
        val option = GetSignInWithGoogleOption.Builder(webClientId).setNonce(hashed).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = try {
            CredentialManager.create(context).getCredential(context, request)
        } catch (e: GetCredentialCancellationException) {
            throw SocialCancelled()
        } catch (e: androidx.credentials.exceptions.GetCredentialException) {
            throw IllegalStateException("${e.type}: ${e.errorMessage}")
        }
        val cred = result.credential
        check(cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) { "unexpected_credential" }
        val google = GoogleIdTokenCredential.createFrom(cred.data)
        SocialToken(idToken = google.idToken, rawNonce = rawNonce, name = google.displayName)
    }
}
