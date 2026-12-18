/**
 * OnboardingRepositoryImpl
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.onboarding.data

import com.billsplitter.app.core.platform.KeyValueStore
import com.billsplitter.app.feature.onboarding.domain.OnboardingRepository

class OnboardingRepositoryImpl(private val store: KeyValueStore) : OnboardingRepository {
    override fun isSeen(): Boolean = store.getString(KEY) == "1"
    override fun markSeen() = store.putString(KEY, "1")

    private companion object { const val KEY = "onboarding_seen" }
}
