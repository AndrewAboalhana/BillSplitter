/**
 * SummaryIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.summary.presentation

sealed interface SummaryIntent {
    data class ToggleExpanded(val personId: String) : SummaryIntent
    data object NewBillClicked : SummaryIntent
    data object BackClicked : SummaryIntent
}
