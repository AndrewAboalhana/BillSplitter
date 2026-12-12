/**
 * ObserveActiveGroupIdUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository
import kotlinx.coroutines.flow.StateFlow

class ObserveActiveGroupIdUseCase(private val repository: GroupsRepository) {
    operator fun invoke(): StateFlow<String?> = repository.activeGroupId
}
