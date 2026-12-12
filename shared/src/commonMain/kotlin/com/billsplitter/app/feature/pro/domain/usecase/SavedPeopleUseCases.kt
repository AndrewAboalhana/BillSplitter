/**
 * SavedPeopleUseCases
 *
 * Saved names use cases used by the People screen.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.domain.usecase

import com.billsplitter.app.feature.pro.domain.model.SavedPerson
import com.billsplitter.app.feature.pro.domain.repository.SavedPeopleRepository

class ListSavedPeopleUseCase(private val repo: SavedPeopleRepository) {
    suspend operator fun invoke(): Result<List<SavedPerson>> = repo.list()
}

class SaveSavedPersonUseCase(private val repo: SavedPeopleRepository) {
    suspend operator fun invoke(name: String): Result<Unit> = repo.save(name.trim())
}

class DeleteSavedPersonUseCase(private val repo: SavedPeopleRepository) {
    suspend operator fun invoke(id: String): Result<Unit> = repo.delete(id)
}
