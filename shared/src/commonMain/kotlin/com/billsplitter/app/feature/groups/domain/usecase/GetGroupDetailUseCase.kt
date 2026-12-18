/**
 * GetGroupDetailUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.model.GroupDetail
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class GetGroupDetailUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(id: String): Result<GroupDetail> = repository.getGroup(id)
}
