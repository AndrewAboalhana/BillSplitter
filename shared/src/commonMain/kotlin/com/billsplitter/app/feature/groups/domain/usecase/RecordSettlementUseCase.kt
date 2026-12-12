/**
 * RecordSettlementUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class RecordSettlementUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(groupId: String, fromId: String, toId: String, amountCents: Long): Result<Unit> {
        if (amountCents <= 0) return Result.failure(BackendException("invalid_amount"))
        if (fromId == toId) return Result.failure(BackendException("invalid_splits"))
        return repository.recordSettlement(groupId, fromId, toId, amountCents)
    }
}
