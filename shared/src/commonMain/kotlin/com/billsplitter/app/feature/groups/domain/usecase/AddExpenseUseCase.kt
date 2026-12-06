package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

/** Validates the form, splits equally between [participantIds] and saves. */
class AddExpenseUseCase(
    private val repository: GroupsRepository,
    private val splitEqually: SplitEquallyUseCase,
) {
    suspend operator fun invoke(
        groupId: String,
        title: String,
        amountText: String,
        paidById: String,
        participantIds: List<String>,
    ): Result<Unit> {
        val cents = amountText.toCentsOrZero()
        if (title.trim().length !in 1..80) return Result.failure(BackendException("invalid_title"))
        if (cents <= 0) return Result.failure(BackendException("invalid_amount"))
        if (participantIds.isEmpty() || paidById.isBlank()) return Result.failure(BackendException("invalid_splits"))
        return repository.createExpense(groupId, title.trim(), cents, paidById, splitEqually(cents, participantIds))
    }
}
