/**
 * OnboardingIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.presentation

sealed interface OnboardingIntent {
    data object StartClicked : OnboardingIntent
    data object SignInClicked : OnboardingIntent
}
