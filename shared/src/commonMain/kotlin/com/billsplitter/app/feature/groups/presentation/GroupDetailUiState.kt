/**
 * GroupDetailUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.GroupDetail
import com.billsplitter.app.feature.groups.domain.model.Transfer

enum class GroupView { Overview, Settle, Manage }

data class GroupDetailUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val detail: GroupDetail? = null,
    val transfers: List<Transfer> = emptyList(),
    /** Plain invite code, shown once after creating it. */
    val inviteCode: String? = null,
    val inviteForName: String? = null,
    val isBusy: Boolean = false,
    val actionError: String? = null,
    val showAddGhost: Boolean = false,
    val ghostName: String = "",
    val confirmLeave: Boolean = false,
    val confirmRemoveMemberId: String? = null,
    /** Name-only member who can't be removed yet: their balance is still open. */
    val removeBlockedId: String? = null,
    val confirmDeleteExpenseId: String? = null,
    val confirmSettle: Transfer? = null,
    val view: GroupView = GroupView.Overview,
    val showDueDialog: Boolean = false,
    val dueCalendar: Boolean = false,
) : BaseUiState
