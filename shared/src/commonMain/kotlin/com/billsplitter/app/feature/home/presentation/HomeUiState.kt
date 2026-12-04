package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.settings.domain.model.AiProvider

data class HomeUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val provider: AiProvider = AiProvider.Gemini,
    val model: String = "",
    val hasKey: Boolean = false,
) : BaseUiState
