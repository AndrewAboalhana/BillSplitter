package com.billsplitter.app.feature.groups.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.groups.domain.usecase.CreateGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ListGroupsUseCase
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class GroupsViewModel(
    observeUser: ObserveAuthUserUseCase,
    private val listGroups: ListGroupsUseCase,
    private val createGroup: CreateGroupUseCase,
    private val openGroup: OpenGroupUseCase,
    private val pendingInvite: com.billsplitter.app.core.deeplink.PendingInvite,
    observePro: com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase,
) : BaseViewModel<GroupsIntent, GroupsUiState, GroupsUiEffect>(GroupsUiState()) {

    init {
        viewModelScope.launch { observePro().collect { p -> setState { copy(isPro = p.isPro) } } }
        viewModelScope.launch {
            observeUser().map { it?.id }.distinctUntilChanged().collect { id ->
                if (id == null) setState { GroupsUiState() } else { setState { copy(signedIn = true) }; load() }
            }
        }
    }

    override fun onIntent(intent: GroupsIntent) {
        when (intent) {
            GroupsIntent.Refresh -> if (uiState.value.signedIn) viewModelScope.launch { load(silent = uiState.value.loaded) }
            GroupsIntent.RetryClicked -> viewModelScope.launch { load() }
            is GroupsIntent.GroupClicked -> { openGroup(intent.id); sendEffect(GroupsUiEffect.Navigation.ToGroup) }
            GroupsIntent.NewGroupClicked ->
                // Free plan = one group. The server enforces it too; this just avoids a pointless form.
                if (!uiState.value.isPro && uiState.value.groups.isNotEmpty()) setState { copy(showLimit = true) }
                else setState { copy(showCreate = true, newName = "", createError = null) }
            GroupsIntent.LimitDismissed -> setState { copy(showLimit = false) }
            GroupsIntent.UpgradeClicked -> { setState { copy(showLimit = false) }; sendEffect(GroupsUiEffect.Navigation.ToPro) }
            is GroupsIntent.NameChanged -> setState { copy(newName = intent.value, createError = null) }
            GroupsIntent.CreateCancelled -> setState { copy(showCreate = false, createError = null) }
            GroupsIntent.CreateConfirmed -> create()
            GroupsIntent.JoinClicked -> sendEffect(GroupsUiEffect.Navigation.ToJoin)
            GroupsIntent.SignInClicked -> sendEffect(GroupsUiEffect.Navigation.ToAuth)
            GroupsIntent.BackClicked -> sendEffect(GroupsUiEffect.Navigation.NavigateBack)
        }
    }

    private suspend fun load(silent: Boolean = false) {
        if (!silent) setState { copy(isLoading = true, errorMessage = null) }
        listGroups()
            .onSuccess { list -> setState { copy(isLoading = false, loaded = true, groups = list, errorMessage = null) } }
            .onFailure { e -> setState { copy(isLoading = false, errorMessage = if (silent) errorMessage else e.toUserMessage()) } }
    }

    private fun create() {
        if (uiState.value.isCreating) return
        // An invite code pasted as a group name must join that group, not create one named after the code.
        if (pendingInvite.offerIfCode(uiState.value.newName)) {
            setState { copy(showCreate = false, newName = "", createError = null) }
            return
        }
        viewModelScope.launch {
            setState { copy(isCreating = true, createError = null) }
            createGroup(uiState.value.newName)
                .onSuccess { id ->
                    setState { copy(isCreating = false, showCreate = false, newName = "") }
                    openGroup(id)
                    sendEffect(GroupsUiEffect.Navigation.ToGroup)
                }
                .onFailure { e ->
                    if ((e as? com.billsplitter.app.core.backend.BackendException)?.code == "group_limit") setState { copy(isCreating = false, showCreate = false, showLimit = true) }
                    else setState { copy(isCreating = false, createError = e.toUserMessage()) }
                }
        }
    }
}
