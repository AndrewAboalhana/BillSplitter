/**
 * HomeBillsUiEffect — one-shot events of «فواتير البيت».
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.bills

internal sealed interface HomeBillsUiEffect {
    sealed interface Navigation : HomeBillsUiEffect {
        data object NavigateBack : Navigation
    }
}
