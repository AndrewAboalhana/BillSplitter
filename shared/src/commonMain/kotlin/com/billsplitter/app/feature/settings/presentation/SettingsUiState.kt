package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.settings.domain.model.AppSettings

data class SettingsUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val form: AppSettings = AppSettings(),
) : BaseUiState
