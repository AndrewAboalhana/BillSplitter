/**
 * PreviewInviteUseCase
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.domain.usecase

import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.feature.groups.domain.model.InvitePreview
import com.billsplitter.app.feature.groups.domain.repository.GroupsRepository

class PreviewInviteUseCase(private val repository: GroupsRepository) {
    suspend operator fun invoke(code: String): Result<InvitePreview> = repository.previewInvite(InviteLinks.normalize(code))
}
