package com.billsplitter.app.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.feature.auth.domain.usecase.ObserveAuthUserUseCase
import com.billsplitter.app.feature.scan.domain.usecase.ObserveScanQuotaUseCase
import com.billsplitter.app.feature.scan.domain.usecase.RefreshScanQuotaUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the header pill shows: signed-out prompt (red) or the scans left today (green, amber at 0). */
data class AccountBadge(val ready: Boolean, val text: String) {
    companion object {
        val SignedOut = AccountBadge(false, "سجّل دخول عشان تمسح فواتير")
    }
}

/** Read-only view of account + scan quota for the app header. App-level, shared by every screen. */
class AccountBadgeViewModel(
    observeUser: ObserveAuthUserUseCase,
    observeQuota: ObserveScanQuotaUseCase,
    private val refreshQuota: RefreshScanQuotaUseCase,
) : ViewModel() {

    private val user = observeUser()

    val badge: StateFlow<AccountBadge> = combine(user, observeQuota()) { u, q ->
        when {
            u == null -> AccountBadge.SignedOut
            q == null -> AccountBadge(true, "أهلاً ${u.displayName}")
            q.exhausted -> AccountBadge(false, "خلّصت مسحات النهارده (${q.used}/${q.limit})")
            else -> AccountBadge(true, "متبقي ${q.remaining} من ${q.limit} مسحات النهارده")
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountBadge.SignedOut)

    init {
        // Load the quota on sign-in / app start; drop it on sign-out.
        viewModelScope.launch {
            user.collect { u -> if (u != null) refreshQuota() else refreshQuota.clear() }
        }
    }
}
