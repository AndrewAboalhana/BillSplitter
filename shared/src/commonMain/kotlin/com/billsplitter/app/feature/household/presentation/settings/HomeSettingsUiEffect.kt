/**
 * HomeSettingsUiEffect — one-shot events of the home settings.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.settings

internal sealed interface HomeSettingsUiEffect {
    sealed interface Navigation : HomeSettingsUiEffect { data object NavigateBack : Navigation }
}
