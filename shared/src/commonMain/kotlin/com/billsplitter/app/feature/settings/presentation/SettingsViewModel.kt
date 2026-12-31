/**
 * SettingsViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.usecase.DeleteAccountUseCase
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.auth.domain.usecase.SignOutUseCase
import com.billsplitter.app.feature.scan.domain.usecase.ObserveScanQuotaUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import com.billsplitter.app.feature.settings.domain.usecase.RevokeAiConsentUseCase
import com.billsplitter.app.feature.groups.domain.usecase.GetMyInstapayAddressUseCase
import com.billsplitter.app.feature.groups.domain.usecase.SetInstapayAddressUseCase
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val remoteConfig: com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase,
    observeUser: ObserveAuthUserUseCase,
    observeQuota: ObserveScanQuotaUseCase,
    observeSettings: ObserveSettingsUseCase,
    private val signOut: SignOutUseCase,
    private val deleteAccount: DeleteAccountUseCase,
    private val revokeConsent: RevokeAiConsentUseCase,
    private val getInstapay: GetMyInstapayAddressUseCase,
    private val saveInstapay: SetInstapayAddressUseCase,
    private val setTheme: com.billsplitter.app.feature.settings.domain.usecase.SetThemeUseCase,
    private val setLanguage: com.billsplitter.app.feature.settings.domain.usecase.SetLanguageUseCase,
    observePro: com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase,
    private val refreshPro: com.billsplitter.app.feature.pro.domain.usecase.RefreshProUseCase,
    private val getMyProfile: com.billsplitter.app.feature.profile.domain.usecase.GetMyProfileUseCase,
) : BaseViewModel<SettingsIntent, SettingsUiState, SettingsUiEffect>(SettingsUiState()) {

    init {
        viewModelScope.launch { remoteConfig().collect { c -> setState { copy(supportEmail = c?.supportEmail.orEmpty(), storeUrl = c?.storeUrl.orEmpty(), proEnabled = c?.isOn(com.billsplitter.app.feature.update.domain.model.Flags.PRO) ?: true) } } }
        viewModelScope.launch {
            combine(observeUser(), observeQuota(), observeSettings()) { u, q, s -> Triple(u, q, s) }.collect { (u, q, s) ->
                val signedInNow = u != null && uiState.value.user == null
                setState { copy(user = u, quota = q, aiConsentGiven = s.aiConsentGiven || s.aiTextConsentGiven, theme = s.theme, language = s.language) }
                if (signedInNow) { loadInstapay(); refreshPro(); loadAvatar() }
                if (u == null) setState { copy(avatarUrl = null) }
            }
        }
        viewModelScope.launch { observePro().collect { p -> setState { copy(isPro = p.isPro) } } }
    }

    override fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.ProfileClicked -> sendEffect(SettingsUiEffect.Navigation.ToProfile)
            SettingsIntent.Shown -> if (uiState.value.user != null) loadAvatar()
            SettingsIntent.SignInClicked -> sendEffect(SettingsUiEffect.Navigation.ToAuth)
            SettingsIntent.ProClicked -> sendEffect(SettingsUiEffect.Navigation.ToPro)
            SettingsIntent.HomeClicked -> sendEffect(SettingsUiEffect.Navigation.ToHome)
            SettingsIntent.MemoriesClicked -> sendEffect(SettingsUiEffect.Navigation.ToMemories)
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
                sendEffect(SettingsUiEffect.Ui.ShowMessage(tr("اتلغت الموافقة — هنسألك تاني قبل أول مسح", "Consent withdrawn — we'll ask again before your first scan")))
            }
            SettingsIntent.PrivacyPolicyClicked -> sendEffect(SettingsUiEffect.Ui.OpenUrl(PRIVACY_URL))
            SettingsIntent.FeedbackClicked -> remoteConfig().value?.supportEmail?.takeIf { it.isNotBlank() }?.let {
                sendEffect(SettingsUiEffect.Ui.OpenUrl("mailto:$it?subject=Split%20feedback"))
            }
            SettingsIntent.RateClicked -> remoteConfig().value?.storeUrl?.takeIf { it.isNotBlank() }?.let { sendEffect(SettingsUiEffect.Ui.OpenUrl(it)) }
            is SettingsIntent.InstapayChanged -> setState { copy(instapayText = intent.value.take(80)) }
            SettingsIntent.InstapaySaveClicked -> saveInstapayAddress()
            is SettingsIntent.ThemeSelected -> setTheme(intent.mode)
            is SettingsIntent.LanguageSelected -> setLanguage(intent.language)
            SettingsIntent.BackClicked -> sendEffect(SettingsUiEffect.Navigation.NavigateBack)
        }
    }

    private fun loadInstapay() {
        viewModelScope.launch {
            getInstapay().onSuccess { a -> setState { copy(instapayText = a, instapaySaved = a) } }
        }
    }

    private fun saveInstapayAddress() {
        val value = uiState.value.instapayText.trim()
        if (uiState.value.isSavingInstapay) return
        viewModelScope.launch {
            setState { copy(isSavingInstapay = true, errorMessage = null) }
            saveInstapay(value)
                .onSuccess {
                    setState { copy(isSavingInstapay = false, instapayText = value, instapaySaved = value) }
                    sendEffect(SettingsUiEffect.Ui.ShowMessage(if (value.isEmpty()) tr("اتشال عنوان InstaPay", "InstaPay address removed") else tr("اتحفظ عنوان InstaPay", "InstaPay address saved")))
                }
                .onFailure { e -> setState { copy(isSavingInstapay = false, errorMessage = e.toUserMessage()) } }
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
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = if (e is com.billsplitter.app.core.auth.SocialCancelled) null else e.toUserMessage()) } }
        }
    }

    private companion object {
        const val PRIVACY_URL = "https://andrewaboalhana.github.io/BillSplitter/privacy-policy.html"
    }

    /** Profile photo for the header (changes made on the profile screen show when this tab is shown again). */
    private fun loadAvatar() {
        viewModelScope.launch { getMyProfile().onSuccess { p -> setState { copy(avatarUrl = p.avatarUrl) } } }
    }
}
