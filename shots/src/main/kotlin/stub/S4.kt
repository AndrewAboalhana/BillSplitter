package com.billsplitter.app.feature.settings.presentation
data class AccountBadge(val ready: Boolean, val text: String) { companion object { val SignedOut = AccountBadge(false, "") } }
