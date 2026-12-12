/**
 * AuthViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.presentation

import com.billsplitter.app.feature.auth.domain.usecase.SignInWithProviderUseCase
import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.model.SignUpOutcome
import com.billsplitter.app.feature.auth.domain.usecase.SignInUseCase
import com.billsplitter.app.feature.auth.domain.usecase.SignUpUseCase
import kotlinx.coroutines.launch

class AuthViewModel(
    private val signIn: SignInUseCase,
    private val signUp: SignUpUseCase,
    private val signInWithProvider: SignInWithProviderUseCase,
) : BaseViewModel<AuthIntent, AuthUiState, AuthUiEffect>(AuthUiState()) {

    override fun onIntent(intent: AuthIntent) {
        when (intent) {
            AuthIntent.ModeToggled -> setState {
                copy(mode = if (mode == AuthMode.SignIn) AuthMode.SignUp else AuthMode.SignIn, errorMessage = null, infoMessage = null)
            }
            is AuthIntent.NameChanged -> setState { copy(name = intent.value, errorMessage = null) }
            is AuthIntent.EmailChanged -> setState { copy(email = intent.value, errorMessage = null) }
            is AuthIntent.PasswordChanged -> setState { copy(password = intent.value, errorMessage = null) }
            AuthIntent.SubmitClicked -> submit()
            is AuthIntent.SocialTokenReceived -> viewModelScope.launch {
                setState { copy(isLoading = true, errorMessage = null, infoMessage = null) }
                signInWithProvider(intent.provider, intent.token)
                    .onSuccess { finish() }
                    .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
            }
            is AuthIntent.SocialFailed -> setState { copy(isLoading = false, errorMessage = intent.message) }
            AuthIntent.BackClicked -> {
                reset()
                sendEffect(AuthUiEffect.Navigation.NavigateBack)
            }
        }
    }

    private fun submit() {
        val s = uiState.value
        if (s.isLoading) return
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null, infoMessage = null) }
            if (s.mode == AuthMode.SignIn) {
                signIn(s.email, s.password)
                    .onSuccess { finish() }
                    .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
            } else {
                signUp(s.name, s.email, s.password)
                    .onSuccess { outcome ->
                        if (outcome == SignUpOutcome.SignedIn) finish()
                        else setState {
                            copy(isLoading = false, mode = AuthMode.SignIn, password = "",
                                infoMessage = tr("بعتنالك رسالة تفعيل على الإيميل — فعّل الحساب وبعدين سجّل دخول", "We sent an activation email — confirm your account, then sign in"))
                        }
                    }
                    .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
            }
        }
    }

    private fun finish() {
        reset()
        sendEffect(AuthUiEffect.Navigation.Done)
    }

    /** Never keep a typed password around after the screen is done. */
    private fun reset() = setState { AuthUiState(mode = mode, email = email) }
}
