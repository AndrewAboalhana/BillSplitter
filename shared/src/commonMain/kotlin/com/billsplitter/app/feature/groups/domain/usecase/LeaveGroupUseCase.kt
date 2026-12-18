/**
 * LeaveGroupUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class LeaveGroupUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String): Result<Unit> = repository.leaveGroup(groupId)
}
