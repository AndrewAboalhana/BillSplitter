package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.scan.domain.model.ScanQuota

data class SettingsUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val user: AuthUser? = null,
    val quota: ScanQuota? = null,
    val aiConsentGiven: Boolean = false,
    val showSignOutConfirm: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val instapayText: String = "",
    val instapaySaved: String = "",
    val isSavingInstapay: Boolean = false,
) : BaseUiState
