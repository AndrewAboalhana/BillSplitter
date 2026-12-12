/**
 * MarkNotificationsReadUseCase — marks the given ids (or everything) read via the `mark_notifications_read` RPC.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.domain.usecase

import com.billsplitter.app.feature.notifications.domain.repository.NotificationsRepository

class MarkNotificationsReadUseCase(private val repository: NotificationsRepository) {
    suspend operator fun invoke(ids: List<String>? = null): Result<Unit> = repository.markRead(ids)
}
