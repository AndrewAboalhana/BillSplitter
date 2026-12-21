/**
 * GroupsUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface GroupsUiEffect {
    sealed interface Navigation : GroupsUiEffect {
        data object ToGroup : Navigation
        data object ToJoin : Navigation
        data object ToAuth : Navigation
        data object ToPro : Navigation
        data object NavigateBack : Navigation
    }
}
