/**
 * OnboardingUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.domain

class IsOnboardingSeenUseCase(private val repository: OnboardingRepository) {
    operator fun invoke(): Boolean = repository.isSeen()
}

class CompleteOnboardingUseCase(private val repository: OnboardingRepository) {
    operator fun invoke() = repository.markSeen()
}
