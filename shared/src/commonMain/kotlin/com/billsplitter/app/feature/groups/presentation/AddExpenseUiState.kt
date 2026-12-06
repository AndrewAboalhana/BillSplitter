package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.Member

data class AddExpenseUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val groupName: String = "",
    val members: List<Member> = emptyList(),
    val title: String = "",
    val amountText: String = "",
    val paidById: String = "",
    val participantIds: Set<String> = emptySet(),
    /** Set when the expense was split by items: cents per member. Editing the amount or the people clears it. */
    val itemSplits: Map<String, Long>? = null,
    val isSaving: Boolean = false,
    val formError: String? = null,
) : BaseUiState
