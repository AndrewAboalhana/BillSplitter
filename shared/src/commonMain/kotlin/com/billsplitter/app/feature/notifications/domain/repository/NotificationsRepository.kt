/**
 * NotificationsRepository — the signed-in user's feed: latest 50 rows and marking them read.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.domain.repository

import com.billsplitter.app.feature.notifications.domain.model.AppNotification

interface NotificationsRepository {
    suspend fun latest(): Result<List<AppNotification>>
    /** Marks [ids] read, or all of mine when null. */
    suspend fun markRead(ids: List<String>? = null): Result<Unit>
}
