/**
 * PendingInvite
 *
 * Created by Andrew Abo Alhana — AA
 */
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

    /** A profile link (billsplitter://u/name) opened the app: the @username to show. */
    private val _profile = MutableStateFlow<String?>(null)
    val profile: StateFlow<String?> = _profile.asStateFlow()
    fun openProfile(username: String) { _profile.value = username.lowercase() }
    fun consumeProfile() { _profile.value = null }

    fun handleLink(url: String): Boolean {
        ProfileLinks.parse(url)?.let { _profile.value = it; return true }
        val parsed = InviteLinks.parse(url) ?: return false
        _code.value = parsed
        return true
    }

    /** True (and the join screen opens) when [raw] is shaped like an invite code, e.g. pasted into a text field by mistake. */
    fun offerIfCode(raw: String): Boolean {
        val t = raw.trim()
        if (t.isEmpty() || !t.all { it.isLetterOrDigit() || it == '-' } || t.any { it.code > 127 }) return false
        val code = InviteLinks.normalize(t)
        if (code.length != InviteLinks.CODE_LENGTH) return false
        _code.value = code
        return true
    }

    fun clear() { _code.value = null }
}
