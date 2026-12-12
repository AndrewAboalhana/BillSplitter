/**
 * GroupsIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface GroupsIntent {
    data class IconPicked(val key: String) : GroupsIntent
    /** Screen entered: reload quietly. */
    data object Refresh : GroupsIntent
    data object RetryClicked : GroupsIntent
    data class GroupClicked(val id: String) : GroupsIntent
    data object NewGroupClicked : GroupsIntent
    data class NameChanged(val value: String) : GroupsIntent
    data object CreateConfirmed : GroupsIntent
    data object CreateCancelled : GroupsIntent
    data object JoinClicked : GroupsIntent
    data object SignInClicked : GroupsIntent
    data object LimitDismissed : GroupsIntent
    data object UpgradeClicked : GroupsIntent
    data object BackClicked : GroupsIntent
}
