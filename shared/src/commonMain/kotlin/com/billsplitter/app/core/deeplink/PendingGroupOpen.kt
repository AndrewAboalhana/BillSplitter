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
}
