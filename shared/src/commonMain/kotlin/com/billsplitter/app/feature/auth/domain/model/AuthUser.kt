package com.billsplitter.app.feature.auth.domain.model

data class AuthUser(val id: String, val email: String, val displayName: String)

enum class SignUpOutcome { SignedIn, ConfirmEmail }
