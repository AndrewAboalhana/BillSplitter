/**
 * OnboardingUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.presentation

import com.billsplitter.app.core.base.BaseUiState

data class OnboardingUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
) : BaseUiState
