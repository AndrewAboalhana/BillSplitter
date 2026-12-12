/**
 * RemoveMemberUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class RemoveMemberUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String, memberId: String): Result<Boolean> = repository.removeMember(groupId, memberId)
}
