/**
 * ListGroupsUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class ListGroupsUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(): Result<List<GroupSummary>> = repository.listGroups()
}
