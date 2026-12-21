/**
 * JoinGroupIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

sealed interface JoinGroupIntent {
    /** Screen entered: pick up a code that arrived by link. */
    data object Started : JoinGroupIntent
    data class CodeChanged(val value: String) : JoinGroupIntent
    data object CheckClicked : JoinGroupIntent
    data object JoinClicked : JoinGroupIntent
    data object OpenGroupClicked : JoinGroupIntent
    data object SignInClicked : JoinGroupIntent
    data object LimitDismissed : JoinGroupIntent
    data object UpgradeClicked : JoinGroupIntent
    data object BackClicked : JoinGroupIntent
}
