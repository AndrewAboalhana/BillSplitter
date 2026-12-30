/**
 * ProfileUiState — own profile ("حسابي") + its editor.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.profile.domain.model.MyProfile
import com.billsplitter.app.feature.profile.domain.model.ProfileAccent
import com.billsplitter.app.feature.profile.domain.model.ProfileTitle

enum class UsernameStatus { Idle, Checking, Available, Taken, Invalid }

data class ProfileUiState(
    override val isLoading: Boolean = true,
    override val errorMessage: String? = null,
    val profile: MyProfile? = null,
    val isPro: Boolean = false,
    // editor
    val editName: String = "",
    val editUsername: String = "",
    val usernameStatus: UsernameStatus = UsernameStatus.Idle,
    val editTitle: ProfileTitle? = null,
    val editAccent: ProfileAccent = ProfileAccent.Forest,
    val editPrivate: Boolean = false,
    val editInstapay: String = "",
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    // remote config
    val searchEnabled: Boolean = true,
    /** «تحليلك» is on for this account. */
    val analysisEnabled: Boolean = false,
    val shareCardEnabled: Boolean = true,
    // find a friend by @username
    val search: String = "",
    // sheets
    val showShareCard: Boolean = false,
    val showQr: Boolean = false,
) : BaseUiState {
    val canSave: Boolean get() = !isSaving && editName.isNotBlank() &&
        usernameStatus != UsernameStatus.Taken && usernameStatus != UsernameStatus.Invalid && usernameStatus != UsernameStatus.Checking
}
