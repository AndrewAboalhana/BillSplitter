/**
 * AuthUiState
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.auth.presentation

import com.billsplitter.app.core.base.BaseUiState

enum class AuthMode { SignIn, SignUp }

data class AuthUiState(
    override val isLoading: Boolean = false,
    override val errorMessage: String? = null,
    val mode: AuthMode = AuthMode.SignIn,
    val name: String = "",
    val email: String = "",
    val password: String = "",
    /** Shown after sign-up when the project requires email confirmation. */
    val infoMessage: String? = null,
) : BaseUiState
