/**
 * AddGhostMemberUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

/** Adds someone by name only (no account yet). They can claim the name later through an invite. */
class AddGhostMemberUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String, name: String): Result<String> {
        if (name.trim().length !in 1..60) return Result.failure(BackendException("invalid_name"))
        return repository.addGhostMember(groupId, name.trim())
    }
}
