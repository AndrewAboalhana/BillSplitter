/**
 * AnalysisIntent — user actions on «تحليلك».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

import com.billsplitter.app.feature.analysis.domain.model.AnalysisPeriod

sealed interface AnalysisIntent {
    data object Load : AnalysisIntent
    data class PeriodSelected(val period: AnalysisPeriod) : AnalysisIntent
    data object BillsToggled : AnalysisIntent
    data object PricesToggled : AnalysisIntent
    data object ProClicked : AnalysisIntent
    data object BackClicked : AnalysisIntent
}
