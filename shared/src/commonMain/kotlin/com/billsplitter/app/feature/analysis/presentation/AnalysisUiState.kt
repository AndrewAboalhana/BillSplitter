/**
 * AnalysisUiState — state of «تحليلك».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.analysis.domain.model.Analysis
import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod
import com.billsplitter.app.feature.analysis.domain.model.SpendReason

data class AnalysisUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val period: AnalysisPeriod = AnalysisPeriod.Month,
    val analysis: Analysis? = null,
    val forecastCents: Long? = null,
    val reason: SpendReason? = null,
    val showBills: Boolean = false,
    val showPrices: Boolean = false,
) : BaseUiState
