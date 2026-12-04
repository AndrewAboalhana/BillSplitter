package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.base.BaseUiState

data class HomeUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
) : BaseUiState
