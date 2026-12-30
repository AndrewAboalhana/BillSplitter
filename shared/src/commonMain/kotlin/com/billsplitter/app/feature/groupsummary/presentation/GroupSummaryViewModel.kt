/**
 * GroupSummaryViewModel — loads the open group's totals for the chosen period.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.groups.domain.usecase.ObserveActiveGroupIdUseCase
import com.billsplitter.app.feature.groupsummary.domain.GroupSummarySession
import com.billsplitter.app.feature.groupsummary.domain.OpenedMember
import com.billsplitter.app.feature.groupsummary.domain.usecase.GetGroupSummaryUseCase
import com.billsplitter.app.feature.groupsummary.domain.usecase.NextPayerUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class GroupSummaryViewModel(
    private val observeActiveGroup: ObserveActiveGroupIdUseCase,
    private val getSummary: GetGroupSummaryUseCase,
    private val nextPayer: NextPayerUseCase,
    private val session: GroupSummarySession,
) : BaseViewModel<GroupSummaryIntent, GroupSummaryUiState, GroupSummaryUiEffect>(GroupSummaryUiState()) {
    private var job: Job? = null
    private var loadedGroup: String? = null

    override fun onIntent(intent: GroupSummaryIntent) {
        when (intent) {
            GroupSummaryIntent.Load -> load()
            is GroupSummaryIntent.PeriodSelected -> if (intent.period != uiState.value.period) { setState { copy(period = intent.period) }; load() }
            is GroupSummaryIntent.MemberClicked -> {
                val s = uiState.value.summary ?: return
                session.opened.value = OpenedMember(loadedGroup ?: return, s.name, s.currency, intent.member, uiState.value.period)
                sendEffect(GroupSummaryUiEffect.Navigation.ToMember)
            }
            GroupSummaryIntent.BackClicked -> sendEffect(GroupSummaryUiEffect.Navigation.NavigateBack)
        }
    }

    private fun load() {
        val id = observeActiveGroup().value ?: return sendEffect(GroupSummaryUiEffect.Navigation.NavigateBack)
        // Root-scoped ViewModel: another group must never flash the previous one's numbers.
        if (id != loadedGroup) { loadedGroup = id; setState { GroupSummaryUiState() } }
        setState { copy(isLoading = true, errorMessage = null) }
        job?.cancel()
        job = viewModelScope.launch {
            getSummary(id, uiState.value.period)
                .onSuccess { s -> setState { copy(isLoading = false, summary = s, nextPayer = nextPayer(s.members)) } }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage(), summary = null) } }
        }
    }
}
