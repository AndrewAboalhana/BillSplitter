/**
 * ProfileRepository
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.domain.repository

import com.billsplitter.app.feature.profile.domain.model.MyProfile
import com.billsplitter.app.feature.profile.domain.model.ProfileEdit
import com.billsplitter.app.feature.profile.domain.model.PublicProfile
import com.billsplitter.app.feature.profile.domain.model.ReportReason

interface ProfileRepository {
    suspend fun getMine(): Result<MyProfile>
    /** null = not found / private / blocked. */
    suspend fun getPublic(username: String): Result<PublicProfile?>
    suspend fun isUsernameAvailable(username: String): Result<Boolean>
    suspend fun update(edit: ProfileEdit): Result<Unit>
    /** [jpeg] already compressed on device; null removes the photo. */
    suspend fun setAvatar(jpeg: ByteArray?): Result<Unit>
    suspend fun setInstapay(address: String): Result<Unit>
    suspend fun report(userId: String, reason: ReportReason): Result<Unit>
    suspend fun block(userId: String, block: Boolean): Result<Unit>
}
