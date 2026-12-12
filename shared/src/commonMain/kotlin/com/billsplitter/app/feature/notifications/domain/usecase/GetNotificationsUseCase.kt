/**
 * GetNotificationsUseCase — latest feed rows; signed-out users get an empty list instead of an error.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.domain.usecase

import com.billsplitter.app.feature.notifications.domain.model.AppNotification
import com.billsplitter.app.feature.notifications.domain.repository.NotificationsRepository

class GetNotificationsUseCase(private val repository: NotificationsRepository) {
    suspend operator fun invoke(): Result<List<AppNotification>> = repository.latest()
}
