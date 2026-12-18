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
}
