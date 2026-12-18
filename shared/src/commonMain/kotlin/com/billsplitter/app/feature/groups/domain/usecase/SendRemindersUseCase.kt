/**
 * SendRemindersUseCase — "فكّره" (one member) / "فكّر الكل" (everyone who owes): creates reminder notifications
 * that reach the phone as push. Returns how many were sent (0 = nobody reachable or already reminded today).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class SendRemindersUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String, memberId: String? = null): Result<Int> = repository.sendReminders(groupId, memberId)
}
