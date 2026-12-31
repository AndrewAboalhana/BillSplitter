/**
 * MemberSummaryUiState — state of one member's summary.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groupsummary.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groupsummary.domain.OpenedMember
import com.billsplitter.app.feature.groupsummary.domain.model.MemberDetail

data class MemberSummaryUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val opened: OpenedMember? = null,
    val detail: MemberDetail? = null,
) : BaseUiState
