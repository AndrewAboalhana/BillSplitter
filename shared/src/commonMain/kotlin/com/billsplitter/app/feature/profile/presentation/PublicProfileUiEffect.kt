/**
 * PublicProfileUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

sealed interface PublicProfileUiEffect {
    sealed interface Navigation : PublicProfileUiEffect {
        data object NavigateBack : Navigation
        data object ToGroup : Navigation
        data object ToMyProfile : Navigation
    }
    sealed interface Ui : PublicProfileUiEffect {
        data class ShowMessage(val message: String) : Ui
        data class ShareText(val text: String) : Ui
        data class CopyText(val text: String) : Ui
    }
}
