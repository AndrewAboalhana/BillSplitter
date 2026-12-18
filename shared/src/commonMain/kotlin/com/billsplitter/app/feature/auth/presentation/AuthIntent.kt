/**
 * AuthIntent
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.presentation

sealed interface AuthIntent {
    data object ModeToggled : AuthIntent
    data class NameChanged(val value: String) : AuthIntent
    data class EmailChanged(val value: String) : AuthIntent
    data class PasswordChanged(val value: String) : AuthIntent
    data object SubmitClicked : AuthIntent
    data object BackClicked : AuthIntent
    /** Native Google/Apple sheet returned a token → exchange it at Supabase. */
    data class SocialTokenReceived(val provider: com.billsplitter.app.core.auth.SocialProvider, val token: com.billsplitter.app.core.auth.SocialToken) : AuthIntent
    /** Native sheet failed (not cancelled) → show the error. */
    data class SocialFailed(val message: String) : AuthIntent
}
