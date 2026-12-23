/**
 * RecapUiEffect — leave, open the paywall, share the recorded story image.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.recap.presentation

sealed interface RecapUiEffect {
    sealed interface Navigation : RecapUiEffect {
        data object NavigateBack : Navigation
        data object ToPro : Navigation
    }
    sealed interface Ui : RecapUiEffect {
        data class ShareStory(val text: String) : Ui
    }
}
