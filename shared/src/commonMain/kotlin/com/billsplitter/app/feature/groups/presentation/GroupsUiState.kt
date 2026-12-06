package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.groups.domain.model.GroupSummary

data class GroupsUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val signedIn: Boolean = false,
    val groups: List<GroupSummary> = emptyList(),
    val loaded: Boolean = false,
    val showCreate: Boolean = false,
    val newName: String = "",
    val isCreating: Boolean = false,
    val createError: String? = null,
    val isPro: Boolean = false,
    val showLimit: Boolean = false,
) : BaseUiState
