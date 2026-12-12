/**
 * JoinGroupViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.core.deeplink.PendingInvite
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.groups.domain.usecase.JoinGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.PreviewInviteUseCase
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class JoinGroupViewModel(
    private val observeUser: ObserveAuthUserUseCase,
    private val pendingInvite: PendingInvite,
    private val previewInvite: PreviewInviteUseCase,
    private val joinGroup: JoinGroupUseCase,
    private val openGroup: OpenGroupUseCase,
) : BaseViewModel<JoinGroupIntent, JoinGroupUiState, JoinGroupUiEffect>(JoinGroupUiState()) {

    init {
        viewModelScope.launch {
            // Signing in (from the prompt on this screen) continues straight into the preview.
            observeUser().map { it != null }.collect { signedIn ->
                setState { copy(signedIn = signedIn) }
                if (signedIn && uiState.value.code.length == InviteLinks.CODE_LENGTH && uiState.value.preview == null) check()
            }
        }
    }

    override fun onIntent(intent: JoinGroupIntent) {
        when (intent) {
            JoinGroupIntent.Started -> pickUpPendingCode()
            is JoinGroupIntent.CodeChanged -> setState {
                copy(code = InviteLinks.normalize(intent.value).take(InviteLinks.CODE_LENGTH), preview = null, errorMessage = null)
            }
            JoinGroupIntent.CheckClicked -> check()
            JoinGroupIntent.JoinClicked -> join()
            JoinGroupIntent.OpenGroupClicked -> uiState.value.preview?.let {
                openGroup(it.groupId)
                pendingInvite.clear()
                sendEffect(JoinGroupUiEffect.Navigation.ToGroup)
            }
            JoinGroupIntent.SignInClicked -> sendEffect(JoinGroupUiEffect.Navigation.ToAuth)
            JoinGroupIntent.LimitDismissed -> setState { copy(showLimit = false) }
            JoinGroupIntent.UpgradeClicked -> { setState { copy(showLimit = false) }; sendEffect(JoinGroupUiEffect.Navigation.ToPro) }
            JoinGroupIntent.BackClicked -> {
                pendingInvite.clear()
                sendEffect(JoinGroupUiEffect.Navigation.NavigateBack)
            }
        }
    }

    private fun pickUpPendingCode() {
        val pending = pendingInvite.code.value
        if (pending != null) {
            setState { JoinGroupUiState(signedIn = signedIn, code = pending) }
            if (uiState.value.signedIn) check()
        } else {
            setState { JoinGroupUiState(signedIn = signedIn) }
        }
    }

    private fun check() {
        val s = uiState.value
        if (s.isLoading) return
        if (s.code.length != InviteLinks.CODE_LENGTH) {
            setState { copy(errorMessage = tr("الكود 10 حروف/أرقام — اتأكد منه", "The code is 10 letters/digits — double-check it")) }
            return
        }
        if (!s.signedIn) return // the screen shows the sign-in prompt instead
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null, preview = null) }
            previewInvite(s.code)
                .onSuccess { p -> setState { copy(isLoading = false, preview = p) } }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }

    private fun join() {
        val s = uiState.value
        if (s.isJoining || s.preview == null) return
        viewModelScope.launch {
            setState { copy(isJoining = true, errorMessage = null) }
            joinGroup(s.code)
                .onSuccess { groupId ->
                    openGroup(groupId)
                    pendingInvite.clear()
                    setState { copy(isJoining = false) }
                    sendEffect(JoinGroupUiEffect.Navigation.ToGroup)
                }
                .onFailure { e ->
                    if ((e as? com.billsplitter.app.core.backend.BackendException)?.code == "group_limit") setState { copy(isJoining = false, showLimit = true) }
                    else setState { copy(isJoining = false, errorMessage = e.toUserMessage()) }
                }
        }
    }
}
