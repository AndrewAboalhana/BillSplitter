/**
 * SignInWithProviderUseCase — finishes Google / Apple sign-in: sends the native ID token to Supabase.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.domain.usecase

import com.billsplitter.app.core.auth.SocialProvider
import com.billsplitter.app.core.auth.SocialToken
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository

class SignInWithProviderUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(provider: SocialProvider, token: SocialToken): Result<Unit> =
        repository.signInWithIdToken(provider.key, token.idToken, token.rawNonce, token.name)
}
