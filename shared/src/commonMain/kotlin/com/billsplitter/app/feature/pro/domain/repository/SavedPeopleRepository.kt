package com.billsplitter.app.feature.pro.domain.repository

import com.billsplitter.app.feature.pro.domain.model.SavedPerson

interface SavedPeopleRepository {
    suspend fun list(): Result<List<SavedPerson>>
    suspend fun save(name: String): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
}
