/**
 * CreateInviteUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class CreateInviteUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String, ghostMemberId: String? = null): Result<String> = repository.createInvite(groupId, ghostMemberId)
}
