/**
 * HomeSettingsIntent — every action in the home settings.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.settings

import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomePrefs

internal sealed interface HomeSettingsIntent {
    data object Shown : HomeSettingsIntent
    data object BackClicked : HomeSettingsIntent
    data class PrefsChanged(val prefs: HomePrefs) : HomeSettingsIntent
    data object HideAmountsToggled : HomeSettingsIntent
    data class StopClicked(val home: HomeOverview) : HomeSettingsIntent
    data object StopConfirmed : HomeSettingsIntent
    data object Dismissed : HomeSettingsIntent
}
