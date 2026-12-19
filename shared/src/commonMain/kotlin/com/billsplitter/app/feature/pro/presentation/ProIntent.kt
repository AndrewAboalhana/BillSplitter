/**
 * ProIntent
 *
 * User actions on the Pro screen (subscribe, restore, manage, sign in, back).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.presentation

sealed interface ProIntent {
    data class PlanSelected(val plan: com.billsplitter.app.core.platform.ProPlan) : ProIntent
    data object SubscribeClicked : ProIntent
    data object RestoreClicked : ProIntent
    data object ManageClicked : ProIntent
    data object SignInClicked : ProIntent
    data object BackClicked : ProIntent
}
