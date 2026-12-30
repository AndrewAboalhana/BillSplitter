/**
 * ProfileIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import com.billsplitter.app.feature.profile.domain.model.ProfileAccent
import com.billsplitter.app.feature.profile.domain.model.ProfileTitle

sealed interface ProfileIntent {
    data object Load : ProfileIntent
    data object BackClicked : ProfileIntent
    data object AnalysisClicked : ProfileIntent
    data object EditClicked : ProfileIntent
    data object UpsellClicked : ProfileIntent
    data object ShareCardClicked : ProfileIntent
    data object ShareLinkClicked : ProfileIntent
    data object QrClicked : ProfileIntent
    data object SheetDismissed : ProfileIntent
    data object PayLinkClicked : ProfileIntent
    data class SearchChanged(val value: String) : ProfileIntent
    data object SearchSubmitted : ProfileIntent
    // editor
    data class NameChanged(val value: String) : ProfileIntent
    data class UsernameChanged(val value: String) : ProfileIntent
    data class TitleSelected(val title: ProfileTitle?) : ProfileIntent
    data class AccentSelected(val accent: ProfileAccent) : ProfileIntent
    data class PrivateToggled(val value: Boolean) : ProfileIntent
    data class InstapayChanged(val value: String) : ProfileIntent
    data object PhotoClicked : ProfileIntent
    data class PhotoPicked(val jpeg: ByteArray) : ProfileIntent
    data object RemovePhotoClicked : ProfileIntent
    data object SaveClicked : ProfileIntent
}
