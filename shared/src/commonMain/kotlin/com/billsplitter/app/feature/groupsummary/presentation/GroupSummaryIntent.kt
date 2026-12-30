/**
 * GroupSummaryIntent — user actions on the group summary screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.model.SummaryPeriod

sealed interface GroupSummaryIntent {
    data object Load : GroupSummaryIntent
    data class PeriodSelected(val period: SummaryPeriod) : GroupSummaryIntent
    data class MemberClicked(val member: MemberSpending) : GroupSummaryIntent
    data object BackClicked : GroupSummaryIntent
}
