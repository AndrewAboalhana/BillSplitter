/**
 * ProfileUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

sealed interface ProfileUiEffect {
    sealed interface Navigation : ProfileUiEffect {
        data object NavigateBack : Navigation
        data object ToAnalysis : Navigation
        data object ToEdit : Navigation
        data object ToPro : Navigation
        data class ToPublicProfile(val username: String) : Navigation
    }
    sealed interface Ui : ProfileUiEffect {
        data class ShowMessage(val message: String) : Ui
        data object PickPhoto : Ui
        /** Capture the visible share card as PNG and share it with [text]. */
        data class ShareCardImage(val text: String) : Ui
        data class ShareText(val text: String) : Ui
    }
}
