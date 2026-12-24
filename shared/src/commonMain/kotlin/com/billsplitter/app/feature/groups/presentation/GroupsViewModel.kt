/**
 * GroupsViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.groups.domain.usecase.CreateGroupUseCase
import com.billsplitter.app.feature.groups.domain.usecase.ListGroupsUseCase
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class GroupsViewModel(
    private val remoteConfig: com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase,
    observeUser: ObserveAuthUserUseCase,
    private val listGroups: ListGroupsUseCase,
    private val getOverview: com.billsplitter.app.feature.groups.domain.usecase.GetGroupsOverviewUseCase,
    private val createGroup: CreateGroupUseCase,
    private val openGroup: OpenGroupUseCase,
    private val pendingInvite: com.billsplitter.app.core.deeplink.PendingInvite,
    observePro: com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase,
    private val ensurePro: com.billsplitter.app.feature.pro.domain.usecase.EnsureProUseCase,
) : BaseViewModel<GroupsIntent, GroupsUiState, GroupsUiEffect>(GroupsUiState()) {

    private var userId: String? = null

    init {
        viewModelScope.launch { observePro().collect { p -> setState { copy(isPro = p.isPro) } } }
        viewModelScope.launch {
            observeUser().map { it?.id }.distinctUntilChanged().collectLatest { id ->
                userId = id
                if (id == null) setState { GroupsUiState() } else {
                    // Last known list first (same as Home); the fresh one replaces it quietly.
                    val last = getOverview.cached(id)
                    setState { copy(signedIn = true, loaded = last != null, groups = last.orEmpty().map { it.group }, balances = last.orEmpty().associate { it.group.id to it.myBalanceCents }) }
                    load(silent = last != null)
                }
            }
        }
    }

    override fun onIntent(intent: GroupsIntent) {
        when (intent) {
            GroupsIntent.Refresh -> if (uiState.value.signedIn) viewModelScope.launch { load(silent = uiState.value.loaded) }
            GroupsIntent.RetryClicked -> viewModelScope.launch { load() }
            is GroupsIntent.GroupClicked -> { openGroup(intent.id); sendEffect(GroupsUiEffect.Navigation.ToGroup) }
            // Free plan = one group (server enforces it too: group_limit). Pro = unlimited.
            // Ask the server first if it hasn't answered yet, so a Pro user never sees the limit by mistake.
            // Server switch (app_config.flags.groups): creating groups can be paused; existing groups keep working.
            GroupsIntent.NewGroupClicked -> viewModelScope.launch {
                val pro = uiState.value.isPro || ensurePro()
                if (!pro && uiState.value.groups.isNotEmpty() && !groupsPaused()) setState { copy(showLimit = true) }
                else setState { copy(showCreate = true, newName = "", newIcon = "sparkle", createError = if (groupsPaused()) pausedText() else null) }
            }
            GroupsIntent.LimitDismissed -> setState { copy(showLimit = false) }
            GroupsIntent.UpgradeClicked -> { setState { copy(showLimit = false) }; sendEffect(GroupsUiEffect.Navigation.ToPro) }
            is GroupsIntent.IconPicked -> setState { copy(newIcon = intent.key) }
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
        // Second pass for the balance chips; the list is already on screen while this loads.
        val id = userId ?: return
        getOverview(id).onSuccess { list -> setState { copy(balances = list.associate { it.group.id to it.myBalanceCents }) } }
    }

    private fun create() {
        if (uiState.value.isCreating) return
        if (groupsPaused()) { setState { copy(createError = pausedText()) }; return }
        // An invite code pasted as a group name must join that group, not create one named after the code.
        if (pendingInvite.offerIfCode(uiState.value.newName)) {
            setState { copy(showCreate = false, newName = "", createError = null) }
            return
        }
        viewModelScope.launch {
            setState { copy(isCreating = true, createError = null) }
            createGroup(uiState.value.newName, uiState.value.newIcon)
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

    private fun groupsPaused() = !remoteConfig.isOn(com.billsplitter.app.feature.update.domain.model.Flags.GROUPS)
    private fun pausedText() = tr("إنشاء الجروبات متوقف مؤقتاً — جرّب كمان شوية", "Creating groups is paused for now — try again later")
}
