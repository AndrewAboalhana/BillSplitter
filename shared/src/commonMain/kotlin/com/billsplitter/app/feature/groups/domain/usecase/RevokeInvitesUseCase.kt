/**
 * RevokeInvitesUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class RevokeInvitesUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String): Result<Unit> = repository.revokeInvites(groupId)
}
