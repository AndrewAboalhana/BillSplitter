package com.billsplitter.app.feature.onboarding.domain

interface OnboardingRepository {
    fun isSeen(): Boolean
    fun markSeen()
}
