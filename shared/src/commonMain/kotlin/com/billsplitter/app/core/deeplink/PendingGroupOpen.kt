/**
 * PendingGroupOpen — a group the app should open because the user tapped a push notification
 * (Android: intent extra "group_id"; iOS later via the Swift shell, see docs/IOS-PENDING.md).
 * AppRoot consumes it once the splash is gone: sets the group active and navigates to GroupDetail.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.deeplink

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PendingGroupOpen {
    private val _groupId = MutableStateFlow<String?>(null)
    val groupId: StateFlow<String?> = _groupId.asStateFlow()

    fun offer(id: String?) { if (!id.isNullOrBlank()) _groupId.value = id }
    fun consume() { _groupId.value = null }

    /** Announcement push tap: a screen key from campaigns.route ("pro", "scan", "groups", "history", "settings", "home"). */
    private val _route = MutableStateFlow<String?>(null)
    val route: StateFlow<String?> = _route.asStateFlow()
    fun offerRoute(r: String?) { if (!r.isNullOrBlank()) _route.value = r }
    fun consumeRoute() { _route.value = null }

    /** Group whose card comes first on the "Settle up" screen (payment claim / reminder push). */
    private val _settleFocus = MutableStateFlow<String?>(null)
    val settleFocus: StateFlow<String?> = _settleFocus.asStateFlow()
    fun focusSettle(id: String?) { if (!id.isNullOrBlank()) _settleFocus.value = id }
    fun consumeSettleFocus() { _settleFocus.value = null }

    /** «بيتنا» push: which group, and which of its tabs. */
    private val _home = MutableStateFlow<Pair<String, String>?>(null)
    val home: StateFlow<Pair<String, String>?> = _home.asStateFlow()
    fun consumeHome() { _home.value = null }

    /** A push was tapped. "settle" pushes carry a group too, but open the settle-up screen, not the group. */
    fun offerTap(groupId: String?, route: String?) {
        if (groupId != null && (route == HOME_SHOP || route == HOME_BILLS)) { _home.value = groupId to route; return }
        offerRoute(route)
        if (route == SETTLE) focusSettle(groupId) else offer(groupId)
    }

    companion object { const val HOME_SHOP = "home_shop"; const val HOME_BILLS = "home_bills"; const val SETTLE = "settle" }
}
