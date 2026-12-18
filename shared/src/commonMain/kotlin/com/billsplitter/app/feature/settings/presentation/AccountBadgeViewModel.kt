/**
 * AccountBadgeViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.presentation

import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.billsplitter.app.core.i18n.tr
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
        val SignedOut = AccountBadge(false, tr("امسح فاتورتك من غير حساب", "Scan your receipt without an account"))
    }
}

/** Read-only view of account + scan quota for the app header. App-level, shared by every screen. */
class AccountBadgeViewModel(
    observeUser: ObserveAuthUserUseCase,
    observeQuota: ObserveScanQuotaUseCase,
    private val refreshQuota: RefreshScanQuotaUseCase,
    observePro: com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase,
) : ViewModel() {

    private val proFlow = observePro()

    private val user = observeUser()

    val badge: StateFlow<AccountBadge> = combine(user, observeQuota()) { u, q ->
        when {
            u == null -> AccountBadge.SignedOut
            q == null -> AccountBadge(true, tr("أهلاً ${u.displayName}", "Hi ${u.displayName}"))
            q.exhausted -> AccountBadge(false, tr("خلّصت مسحات النهارده (${q.used}/${q.limit})", "You've used all of today's scans (${q.used}/${q.limit})"))
            else -> AccountBadge(true, tr("متبقي ${q.remaining} من ${q.limit} مسحات النهارده", "${q.remaining} of ${q.limit} scans left today"))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountBadge.SignedOut)

    init {
        // Load the quota on sign-in / app start; drop it on sign-out.
        viewModelScope.launch {
            user.collect { u -> if (u != null) refreshQuota() else refreshQuota.clear() }
        }
        // Becoming Pro (or lapsing) changes the daily limit (3 ↔ 30): reload it right away, no app restart needed.
        viewModelScope.launch {
            proFlow.map { it.isPro }.distinctUntilChanged().drop(1).collect { refreshQuota() }
        }
    }
}
