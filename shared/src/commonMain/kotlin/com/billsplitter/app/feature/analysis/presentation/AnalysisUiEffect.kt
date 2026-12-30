/**
 * AnalysisUiEffect — one-off navigation of «تحليلك».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.analysis.presentation

sealed interface AnalysisUiEffect {
    sealed interface Navigation : AnalysisUiEffect {
        data object NavigateBack : Navigation
        data object ToPro : Navigation
    }
}
