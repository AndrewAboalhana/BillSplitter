/**
 * RecapViewModel — loads the period chosen in [RecapSession]; reloading after buying Pro restarts the story in its Pro version.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.ui.isoDateOf
import com.billsplitter.app.core.ui.nowMs
import com.billsplitter.app.feature.recap.domain.RecapSession
import com.billsplitter.app.feature.recap.domain.model.RecapPeriod
import com.billsplitter.app.feature.recap.domain.usecase.GetRecapUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class RecapViewModel(
    private val session: RecapSession,
    private val getRecap: GetRecapUseCase,
) : BaseViewModel<RecapIntent, RecapUiState, RecapUiEffect>(RecapUiState()) {
    private var job: Job? = null

    override fun onIntent(intent: RecapIntent) {
        when (intent) {
            RecapIntent.Load -> load()
            RecapIntent.Next -> setState { copy(page = (page + 1).coerceAtMost((pages.size - 1).coerceAtLeast(0))) }
            RecapIntent.Previous -> setState { copy(page = (page - 1).coerceAtLeast(0)) }
            RecapIntent.CloseClicked -> sendEffect(RecapUiEffect.Navigation.NavigateBack)
            RecapIntent.ProClicked -> sendEffect(RecapUiEffect.Navigation.ToPro)
            RecapIntent.ShareClicked -> uiState.value.recap?.let { sendEffect(RecapUiEffect.Ui.ShareStory(RecapCopy.shareText(it))) }
            is RecapIntent.FinishPicked -> setState { copy(finish = intent.finish) }
        }
    }

    private fun load() {
        val period = session.period.value ?: RecapPeriod(isoDateOf(nowMs()).take(4).toInt())
        // Root-scoped ViewModel: another period (or another account's recap) must never flash the previous one.
        setState { copy(isLoading = true, errorMessage = null, recap = null, page = 0) }
        job?.cancel()
        job = viewModelScope.launch {
            getRecap(period)
                .onSuccess { r -> setState { copy(isLoading = false, recap = r) } }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }
}
