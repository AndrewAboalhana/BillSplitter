/**
 * SessionRepository
 *
 * Tells the backend this account is active (last seen, platform, app version) for the admin dashboard stats.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.session.domain.repository

interface SessionRepository {
    /** Best effort: never throws. */
    suspend fun touch(platform: String, versionCode: Int)
}
