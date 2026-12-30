/**
 * GroupSummaryUiState — state of the group summary screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groupsummary.domain.model.GroupSpending
import com.billsplitter.app.feature.groupsummary.domain.model.MemberSpending
import com.billsplitter.app.feature.groupsummary.domain.model.SummaryPeriod

data class GroupSummaryUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val period: SummaryPeriod = SummaryPeriod.All,
    val summary: GroupSpending? = null,
    val nextPayer: MemberSpending? = null,
) : BaseUiState
