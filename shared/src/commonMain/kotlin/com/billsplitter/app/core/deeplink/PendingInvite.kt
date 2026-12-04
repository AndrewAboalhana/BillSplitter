package com.billsplitter.app.core.deeplink

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * An invite code that arrived by link before the user could act on it (app was closed, user signed out…).
 * Platform entry points call [handleLink]; AppRoot opens the join screen, which consumes it.
 */
class PendingInvite {
    private val _code = MutableStateFlow<String?>(null)
    val code: StateFlow<String?> = _code.asStateFlow()

    fun handleLink(url: String): Boolean {
        val parsed = InviteLinks.parse(url) ?: return false
        _code.value = parsed
        return true
    }

    fun clear() { _code.value = null }
}
