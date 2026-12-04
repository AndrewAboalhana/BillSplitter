package com.billsplitter.app.feature.settings.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.usecase.DeleteAccountUseCase
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.auth.domain.usecase.SignOutUseCase
import com.billsplitter.app.feature.scan.domain.usecase.ObserveScanQuotaUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.settings.domain.usecase.RevokeAiConsentUseCase
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class SettingsViewModel(
    observeUser: ObserveAuthUserUseCase,
    observeQuota: ObserveScanQuotaUseCase,
    observeSettings: ObserveSettingsUseCase,
    private val signOut: SignOutUseCase,
    private val deleteAccount: DeleteAccountUseCase,
    private val revokeConsent: RevokeAiConsentUseCase,
) : BaseViewModel<SettingsIntent, SettingsUiState, SettingsUiEffect>(SettingsUiState()) {

    init {
        viewModelScope.launch {
            combine(observeUser(), observeQuota(), observeSettings()) { u, q, s -> Triple(u, q, s) }.collect { (u, q, s) ->
                setState { copy(user = u, quota = q, aiConsentGiven = s.aiConsentGiven) }
            }
        }
    }

    override fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.SignInClicked -> sendEffect(SettingsUiEffect.Navigation.ToAuth)
            SettingsIntent.SignOutClicked -> setState { copy(showSignOutConfirm = true) }
            SettingsIntent.SignOutConfirmed -> {
                setState { copy(showSignOutConfirm = false) }
                signOut()
                sendEffect(SettingsUiEffect.Navigation.NavigateBack)
            }
            SettingsIntent.DeleteAccountClicked -> setState { copy(showDeleteConfirm = true, errorMessage = null) }
            SettingsIntent.DeleteAccountConfirmed -> delete()
            SettingsIntent.DialogDismissed -> setState { copy(showSignOutConfirm = false, showDeleteConfirm = false) }
            SettingsIntent.RevokeConsentClicked -> {
                revokeConsent()
                sendEffect(SettingsUiEffect.Ui.ShowMessage("اتلغت الموافقة — هنسألك تاني قبل أول مسح"))
            }
            SettingsIntent.PrivacyPolicyClicked -> sendEffect(SettingsUiEffect.Ui.OpenUrl(PRIVACY_URL))
            SettingsIntent.BackClicked -> sendEffect(SettingsUiEffect.Navigation.NavigateBack)
        }
    }

    private fun delete() {
        viewModelScope.launch {
            setState { copy(showDeleteConfirm = false, isLoading = true, errorMessage = null) }
            deleteAccount()
                .onSuccess {
                    setState { copy(isLoading = false) }
                    sendEffect(SettingsUiEffect.Navigation.NavigateBack)
                }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }

    private companion object {
        const val PRIVACY_URL = "https://andrewaboalhana.github.io/billsplitter/privacy-policy.html"
    }
}
