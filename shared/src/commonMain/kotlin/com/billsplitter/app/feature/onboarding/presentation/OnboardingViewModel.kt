/**
 * OnboardingViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.presentation

import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.feature.onboarding.domain.CompleteOnboardingUseCase

class OnboardingViewModel(
    private val completeOnboarding: CompleteOnboardingUseCase,
) : BaseViewModel<OnboardingIntent, OnboardingUiState, OnboardingUiEffect>(OnboardingUiState()) {

    override fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            OnboardingIntent.StartClicked -> { completeOnboarding(); sendEffect(OnboardingUiEffect.Navigation.ToHome) }
            OnboardingIntent.SignInClicked -> { completeOnboarding(); sendEffect(OnboardingUiEffect.Navigation.ToSignIn) }
        }
    }
}
