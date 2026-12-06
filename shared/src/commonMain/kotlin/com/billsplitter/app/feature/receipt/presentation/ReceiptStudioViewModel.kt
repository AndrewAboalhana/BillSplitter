package com.billsplitter.app.feature.receipt.presentation

import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.pro.domain.usecase.ObserveProStateUseCase
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptLine
import com.billsplitter.app.feature.receipt.domain.model.ReceiptThemes
import com.billsplitter.app.feature.receipt.domain.usecase.BuildReceiptTextUseCase
import kotlinx.coroutines.launch

class ReceiptStudioViewModel(
    observeBill: ObserveBillUseCase,
    private val calculateShares: CalculateSharesUseCase,
    observePro: ObserveProStateUseCase,
    private val buildText: BuildReceiptTextUseCase,
) : BaseViewModel<ReceiptStudioIntent, ReceiptStudioUiState, ReceiptStudioUiEffect>(ReceiptStudioUiState()) {

    init {
        viewModelScope.launch {
            observeBill().collect { bill ->
                val data = ReceiptData(
                    lines = calculateShares(bill).map { ReceiptLine(it.person.name, it.total.format2()) },
                    total = calculateShares.totals(bill).total.format2(),
                    currency = bill.currency.ifBlank { "ج.م" },
                )
                setState { copy(data = data) }
            }
        }
        viewModelScope.launch { observePro().collect { p -> setState { copy(isPro = p.isPro) } } }
    }

    override fun onIntent(intent: ReceiptStudioIntent) {
        when (intent) {
            // Everyone can preview any theme; the lock is applied when sharing.
            is ReceiptStudioIntent.ThemeSelected -> setState { copy(theme = ReceiptThemes.byId(intent.id)) }
            is ReceiptStudioIntent.CaptionChanged -> setState { copy(caption = intent.text.take(60)) }
            ReceiptStudioIntent.ShareClicked -> share()
            ReceiptStudioIntent.UpgradeClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.ToPro)
            ReceiptStudioIntent.BackClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.NavigateBack)
        }
    }

    private fun share() {
        val s = uiState.value
        if (s.needsPro) { sendEffect(ReceiptStudioUiEffect.Navigation.ToPro); return }
        sendEffect(ReceiptStudioUiEffect.Ui.ShareText(buildText(s.data, s.theme, s.caption, watermark = !s.isPro)))
    }
}
