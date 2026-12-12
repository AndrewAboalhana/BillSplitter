/**
 * JoinGroupUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class JoinGroupUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(code: String): Result<String> = repository.joinGroup(InviteLinks.normalize(code))
}
