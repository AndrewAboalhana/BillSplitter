/**
 * DueDateInstapayUseCases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

/** Owner only (enforced by the RPC). A null date clears it. */
class SetGroupDueDateUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String, isoDate: String?): Result<Unit> = repository.setGroupDueDate(groupId, isoDate)
}

class SetInstapayAddressUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(address: String): Result<Unit> = repository.setInstapayAddress(address.trim())
}

class GetMyInstapayAddressUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(): Result<String> = repository.getMyInstapayAddress()
}
