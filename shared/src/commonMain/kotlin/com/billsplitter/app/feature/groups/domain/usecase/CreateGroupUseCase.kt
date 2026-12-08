/**
 * CreateGroupUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class CreateGroupUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(name: String, icon: String = "sparkle"): Result<String> {
        if (name.trim().length !in 1..60) return Result.failure(BackendException("invalid_name"))
        return repository.createGroup(name.trim(), icon)
    }
}
