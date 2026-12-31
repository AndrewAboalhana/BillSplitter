/**
 * AnalysisViewModel — loads the chosen period; every opening reloads (a new bill, another account or a new Pro plan changes it).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.analysis.domain.usecase.ExplainSpendingUseCase
import com.billsplitter.app.feature.analysis.domain.usecase.ForecastUseCase
import com.billsplitter.app.feature.analysis.domain.usecase.GetAnalysisUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AnalysisViewModel(
    private val getAnalysis: GetAnalysisUseCase,
    private val forecast: ForecastUseCase,
    private val explain: ExplainSpendingUseCase,
) : BaseViewModel<AnalysisIntent, AnalysisUiState, AnalysisUiEffect>(AnalysisUiState()) {
    private var job: Job? = null

    override fun onIntent(intent: AnalysisIntent) {
        when (intent) {
            AnalysisIntent.Load -> load()
            is AnalysisIntent.PeriodSelected -> if (intent.period != uiState.value.period) { setState { copy(period = intent.period) }; load() }
            AnalysisIntent.BillsToggled -> setState { copy(showBills = !showBills) }
            AnalysisIntent.PricesToggled -> setState { copy(showPrices = !showPrices) }
            AnalysisIntent.ProClicked -> sendEffect(AnalysisUiEffect.Navigation.ToPro)
            AnalysisIntent.BackClicked -> sendEffect(AnalysisUiEffect.Navigation.NavigateBack)
        }
    }

    private fun load() {
        setState { AnalysisUiState(period = period) }
        job?.cancel()
        job = viewModelScope.launch {
            getAnalysis(uiState.value.period)
                .onSuccess { a -> setState { copy(isLoading = false, analysis = a, forecastCents = forecast(a), reason = explain(a)) } }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }
}
