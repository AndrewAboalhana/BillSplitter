/**
 * PublicProfileViewModel
 *
 * Loads a profile by @username; "ضيفه لجروب" = pick one of my groups → fresh invite → share sheet
 * (nobody is added to a group without accepting). Report / block from the ⋯ menu.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import com.billsplitter.app.feature.groups.domain.usecase.OpenGroupUseCase
import com.billsplitter.app.feature.profile.domain.usecase.BlockProfileUseCase
import com.billsplitter.app.feature.profile.domain.usecase.GetPublicProfileUseCase
import com.billsplitter.app.feature.profile.domain.usecase.ReportProfileUseCase
import kotlinx.coroutines.launch

class PublicProfileViewModel(
    private val getPublicProfile: GetPublicProfileUseCase,
    private val reportProfile: ReportProfileUseCase,
    private val blockProfile: BlockProfileUseCase,
    private val groups: GroupsRepository,
    private val openGroup: OpenGroupUseCase,
) : BaseViewModel<PublicProfileIntent, PublicProfileUiState, PublicProfileUiEffect>(PublicProfileUiState()) {

    override fun onIntent(intent: PublicProfileIntent) {
        when (intent) {
            is PublicProfileIntent.Open -> open(intent.username)
            PublicProfileIntent.BackClicked -> sendEffect(PublicProfileUiEffect.Navigation.NavigateBack)
            PublicProfileIntent.MenuClicked -> setState { copy(showMenu = true) }
            PublicProfileIntent.ReportClicked -> setState { copy(showMenu = false, showReport = true) }
            is PublicProfileIntent.ReportReasonPicked -> report(intent)
            PublicProfileIntent.BlockClicked -> setState { copy(showMenu = false, showBlockConfirm = true) }
            PublicProfileIntent.BlockConfirmed -> block()
            PublicProfileIntent.AddToGroupClicked -> loadGroups()
            is PublicProfileIntent.GroupPicked -> invite(intent.groupId, intent.groupName)
            PublicProfileIntent.PayLinkClicked -> uiState.value.profile?.instapay?.let {
                sendEffect(PublicProfileUiEffect.Ui.CopyText(it))
                sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("اتنسخ عنوان إنستاباي ✅", "InstaPay address copied ✅")))
            }
            is PublicProfileIntent.SharedGroupClicked -> viewModelScope.launch {
                openGroup(intent.groupId); sendEffect(PublicProfileUiEffect.Navigation.ToGroup)
            }
            PublicProfileIntent.DialogDismissed -> setState { copy(showMenu = false, showReport = false, showBlockConfirm = false, groupChoices = null) }
        }
    }

    private fun open(username: String) {
        if (username.isBlank()) return
        if (username == uiState.value.username && uiState.value.profile != null) return
        setState { PublicProfileUiState(username = username) }
        viewModelScope.launch {
            getPublicProfile(username)
                .onSuccess { p ->
                    if (p?.isMe == true) { sendEffect(PublicProfileUiEffect.Navigation.ToMyProfile); return@onSuccess }
                    setState { copy(isLoading = false, profile = p, notFound = p == null) }
                }
                .onFailure { e ->
                    val rate = (e as? com.billsplitter.app.core.backend.BackendException)?.code == "rate_limited"
                    setState { copy(isLoading = false, errorMessage = if (rate) tr("دوّرت كتير، استنى دقيقة وجرّب تاني", "Too many lookups, wait a minute and try again") else tr("مفيش نت أو حصلت مشكلة، جرّب تاني", "No connection or something went wrong, try again")) }
                }
        }
    }

    private fun report(intent: PublicProfileIntent.ReportReasonPicked) {
        val id = uiState.value.profile?.id ?: return
        setState { copy(showReport = false) }
        viewModelScope.launch {
            reportProfile(id, intent.reason)
                .onSuccess { sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("شكراً، هنراجع البلاغ", "Thanks, we'll review it"))) }
                .onFailure { sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("مقدرناش نبعت البلاغ", "Couldn't send the report"))) }
        }
    }

    private fun block() {
        val id = uiState.value.profile?.id ?: return
        setState { copy(showBlockConfirm = false) }
        viewModelScope.launch {
            blockProfile(id, true)
                .onSuccess {
                    sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("اتعمله بلوك", "Blocked")))
                    sendEffect(PublicProfileUiEffect.Navigation.NavigateBack)
                }
                .onFailure { sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("حصلت مشكلة، جرّب تاني", "Something went wrong, try again"))) }
        }
    }

    private fun loadGroups() {
        viewModelScope.launch {
            setState { copy(isBusy = true) }
            groups.listGroups()
                .onSuccess { list ->
                    setState { copy(isBusy = false, groupChoices = list) }
                    if (list.isEmpty()) sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("اعمل جروب الأول", "Create a group first")))
                }
                .onFailure { setState { copy(isBusy = false) }; sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("مفيش نت، جرّب تاني", "No connection, try again"))) }
        }
    }

    private fun invite(groupId: String, groupName: String) {
        setState { copy(groupChoices = null, isBusy = true) }
        viewModelScope.launch {
            groups.createInvite(groupId)
                .onSuccess { code ->
                    setState { copy(isBusy = false) }
                    sendEffect(PublicProfileUiEffect.Ui.ShareText(InviteLinks.shareText(groupName, code)))
                }
                .onFailure { setState { copy(isBusy = false) }; sendEffect(PublicProfileUiEffect.Ui.ShowMessage(tr("مقدرناش نعمل دعوة", "Couldn't create an invite"))) }
        }
    }
}
