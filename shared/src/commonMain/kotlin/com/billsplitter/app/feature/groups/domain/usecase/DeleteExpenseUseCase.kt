/**
 * DeleteExpenseUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class DeleteExpenseUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(expenseId: String): Result<Unit> = repository.deleteExpense(expenseId)
}
