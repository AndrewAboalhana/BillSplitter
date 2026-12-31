/**
 * AddExpenseUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.backend.BackendException
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.groups.domain.ExpensePart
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
        /** Per-member cents from the item split; must add up to the amount. Null = split equally. */
        customSplits: Map<String, Long>? = null,
        /** Several payers: cents per member, must add up to the amount. Null = [paidById] paid everything. */
        payers: Map<String, Long>? = null,
        /** false = refuse with "possible_duplicate" (body.title) if the same amount was added in the last 24 h. */
        allowDuplicate: Boolean = false,
        /** What [customSplits] are made of (items, service, VAT). */
        parts: List<ExpensePart> = emptyList(),
    ): Result<Unit> {
        val cents = amountText.toCentsOrZero()
        if (title.trim().length !in 1..80) return Result.failure(BackendException("invalid_title"))
        if (cents <= 0) return Result.failure(BackendException("invalid_amount"))
        if (participantIds.isEmpty()) return Result.failure(BackendException("invalid_splits"))
        val paid = payers?.filterValues { it > 0 } ?: if (paidById.isBlank()) emptyMap() else mapOf(paidById to cents)
        if (paid.isEmpty()) return Result.failure(BackendException("invalid_payer"))
        if (paid.values.sum() != cents) return Result.failure(BackendException("payers_mismatch"))
        if (!allowDuplicate) {
            repository.findRecentSameAmount(groupId, cents).getOrNull()?.let { title ->
                return Result.failure(BackendException("possible_duplicate", body = kotlinx.serialization.json.buildJsonObject { put("title", kotlinx.serialization.json.JsonPrimitive(title)) }))
            }
        }
        if (customSplits != null) {
            if (customSplits.isEmpty() || customSplits.values.sum() != cents || customSplits.values.any { it <= 0 }) return Result.failure(BackendException("splits_mismatch"))
            return repository.createExpense(groupId, title.trim(), cents, paid, customSplits, parts)
        }
        return repository.createExpense(groupId, title.trim(), cents, paid, splitEqually(cents, participantIds))
    }
}
