/**
 * SettingsUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.scan.domain.model.ScanQuota
import com.billsplitter.app.feature.settings.domain.model.ThemeMode

data class SettingsUiState(
    /** From app_config: feedback mail + store page (blank = row hidden). */
    val supportEmail: String = "",
    val storeUrl: String = "",
    /** app_config.flags.pro — off hides "جرّب Pro" for free users (Pro users still see their card). */
    val proEnabled: Boolean = true,
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val user: AuthUser? = null,
    /** Profile photo (null = initial). */
    val avatarUrl: String? = null,
    val quota: ScanQuota? = null,
    val aiConsentGiven: Boolean = false,
    val isPro: Boolean = false,
    val theme: ThemeMode = ThemeMode.System,
    val language: com.billsplitter.app.feature.settings.domain.model.AppLanguage = com.billsplitter.app.feature.settings.domain.model.AppLanguage.Ar,
    val showSignOutConfirm: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val instapayText: String = "",
    val instapaySaved: String = "",
    val isSavingInstapay: Boolean = false,
) : BaseUiState
