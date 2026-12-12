/**
 * UpdateUiEffect — open the store listing.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.update.presentation

sealed interface UpdateUiEffect {
    sealed interface Ui : UpdateUiEffect {
        data class OpenUrl(val url: String) : Ui
    }
}
