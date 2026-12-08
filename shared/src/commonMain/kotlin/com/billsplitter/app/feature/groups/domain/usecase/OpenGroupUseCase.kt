/**
 * OpenGroupUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class OpenGroupUseCase(private val repository: GroupsRepository) {
    operator fun invoke(id: String): Unit = repository.openGroup(id)
}
