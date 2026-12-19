/**
 * ScanUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.presentation

sealed interface ScanUiEffect {
    sealed interface Navigation : ScanUiEffect {
        data object ToPeople : Navigation
        data object ToSettings : Navigation
        data object ToAuth : Navigation
        data object ToPro : Navigation
        data object NavigateBack : Navigation
    }

    sealed interface Ui : ScanUiEffect {
        data class ShowMessage(val message: String) : Ui
        data object LaunchCamera : Ui
        data object LaunchGallery : Ui
    }
}
