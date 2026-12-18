/**
 * TrackSessionUseCase
 *
 * Runs for the app's lifetime: each time an account is signed in (and at start when already signed in)
 * it reports platform + build to the backend. Unknown builds (tests, previews) are skipped.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.session.domain.usecase

import com.billsplitter.app.core.app.AppInfo
import com.billsplitter.app.feature.auth.domain.repository.AuthRepository
import com.billsplitter.app.feature.session.domain.repository.SessionRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class TrackSessionUseCase(
    private val auth: AuthRepository,
    private val sessions: SessionRepository,
    private val appInfo: AppInfo,
) {
    suspend operator fun invoke() {
        if (appInfo.platform !in setOf("android", "ios") || appInfo.versionCode == Int.MAX_VALUE) return
        auth.user.map { it?.id }.distinctUntilChanged().collect { id ->
            if (id != null) sessions.touch(appInfo.platform, appInfo.versionCode)
        }
    }
}
