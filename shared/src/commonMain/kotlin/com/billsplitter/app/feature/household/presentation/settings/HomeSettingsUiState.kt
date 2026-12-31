/**
 * HomeSettingsUiState — what I hear about from home, and which groups are homes.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation.settings

import com.billsplitter.app.core.base.BaseUiState
import com.billsplitter.app.feature.household.domain.model.HomeOverview
import com.billsplitter.app.feature.household.domain.model.HomePrefs
import com.billsplitter.app.feature.household.presentation.HomeToast

internal data class HomeSettingsUiState(
    override val isLoading: Boolean = true, override val errorMessage: String? = null, val prefs: HomePrefs? = null, val homes: List<HomeOverview> = emptyList(),
    val shoppingOn: Boolean = false, val billsOn: Boolean = false, val urgentOn: Boolean = false, val suggestOn: Boolean = false,
    /** Widgets are offered on this phone. */ val widgetOn: Boolean = false, val hideAmounts: Boolean = false,
    /** "Stop using this group as a home?" */
    val confirmStop: HomeOverview? = null, val toast: HomeToast? = null,
) : BaseUiState
