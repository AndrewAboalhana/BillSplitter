/**
 * Profile use cases
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.domain.usecase

import com.billsplitter.app.feature.profile.domain.model.ProfileEdit
import com.billsplitter.app.feature.profile.domain.model.ReportReason
import com.billsplitter.app.feature.profile.domain.repository.ProfileRepository

class GetMyProfileUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke() = repository.getMine()
}

class GetPublicProfileUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(username: String) = repository.getPublic(username.trim().lowercase())
}

class CheckUsernameUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(username: String) = repository.isUsernameAvailable(username.trim().lowercase())
}

class UpdateProfileUseCase(private val repository: ProfileRepository) {
    /** Free accounts never send Pro-only fields (the server rejects them anyway). */
    suspend operator fun invoke(edit: ProfileEdit, isPro: Boolean) = repository.update(
        edit.copy(
            name = edit.name.trim(),
            username = edit.username.trim().lowercase(),
            title = if (isPro) edit.title else null,
            accent = if (isPro) edit.accent else null,
        ),
    )
}

class SetAvatarUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(jpeg: ByteArray?) = repository.setAvatar(jpeg)
}

class SetInstapayUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(address: String) = repository.setInstapay(address.trim())
}

class ReportProfileUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(userId: String, reason: ReportReason) = repository.report(userId, reason)
}

class BlockProfileUseCase(private val repository: ProfileRepository) {
    suspend operator fun invoke(userId: String, block: Boolean = true) = repository.block(userId, block)
}
