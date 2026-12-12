/**
 * OnboardingUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.presentation

sealed interface OnboardingUiEffect {
    sealed interface Navigation : OnboardingUiEffect {
        data object ToHome : Navigation
        data object ToSignIn : Navigation
    }
}
