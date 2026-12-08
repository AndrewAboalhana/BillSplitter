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
}
