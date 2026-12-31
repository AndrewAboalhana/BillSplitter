/**
 * GroupSummaryUiEffect — one-off navigation of the group summary screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

sealed interface GroupSummaryUiEffect {
    sealed interface Navigation : GroupSummaryUiEffect {
        data object NavigateBack : Navigation
        data object ToMember : Navigation
    }
}
