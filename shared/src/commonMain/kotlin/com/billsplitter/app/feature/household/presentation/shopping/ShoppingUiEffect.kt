/**
 * ShoppingUiEffect — one-shot events of «هات معاك».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.shopping

internal sealed interface ShoppingUiEffect {
    sealed interface Navigation : ShoppingUiEffect {
        data object NavigateBack : Navigation
    }
    sealed interface Ui : ShoppingUiEffect {
        data object TakePhoto : Ui
        data object PickPhoto : Ui
        data object Listen : Ui
    }
}
