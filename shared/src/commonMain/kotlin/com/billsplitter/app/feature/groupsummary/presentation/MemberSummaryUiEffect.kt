/**
 * MemberSummaryUiEffect — one-off navigation of a member's summary.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

sealed interface MemberSummaryUiEffect {
    sealed interface Navigation : MemberSummaryUiEffect { data object NavigateBack : Navigation }
}
