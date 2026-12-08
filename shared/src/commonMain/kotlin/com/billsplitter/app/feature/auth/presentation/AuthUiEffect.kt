/**
 * AuthUiEffect
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.presentation

sealed interface AuthUiEffect {
    sealed interface Navigation : AuthUiEffect {
        /** Signed in: return to whatever asked for the login. */
        data object Done : Navigation
        data object NavigateBack : Navigation
    }
}
