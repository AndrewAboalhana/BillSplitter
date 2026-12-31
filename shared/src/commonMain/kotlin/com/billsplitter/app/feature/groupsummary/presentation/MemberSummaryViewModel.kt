/**
 * MemberSummaryViewModel — loads what the opened member paid for and what their share is made of.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.groupsummary.domain.GroupSummarySession
import com.billsplitter.app.feature.groupsummary.domain.usecase.GetMemberSummaryUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MemberSummaryViewModel(
    private val session: GroupSummarySession,
    private val getMember: GetMemberSummaryUseCase,
) : BaseViewModel<MemberSummaryIntent, MemberSummaryUiState, MemberSummaryUiEffect>(MemberSummaryUiState()) {
    private var job: Job? = null

    override fun onIntent(intent: MemberSummaryIntent) {
        when (intent) {
            MemberSummaryIntent.Load -> load()
            MemberSummaryIntent.BackClicked -> sendEffect(MemberSummaryUiEffect.Navigation.NavigateBack)
        }
    }

    private fun load() {
        val o = session.opened.value ?: return sendEffect(MemberSummaryUiEffect.Navigation.NavigateBack)
        setState { MemberSummaryUiState(opened = o) }
        job?.cancel()
        job = viewModelScope.launch {
            getMember(o.groupId, o.member.id, o.period)
                .onSuccess { d -> setState { copy(isLoading = false, detail = d) } }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }
}
