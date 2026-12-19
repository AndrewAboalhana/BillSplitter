/**
 * JoinGroupUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface JoinGroupUiEffect {
    sealed interface Navigation : JoinGroupUiEffect {
        data object ToGroup : Navigation
        data object ToAuth : Navigation
        data object ToPro : Navigation
        data object NavigateBack : Navigation
    }
}
