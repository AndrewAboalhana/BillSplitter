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
import com.billsplitter.app.feature.receipt.domain.ReceiptSource
import com.billsplitter.app.feature.receipt.domain.usecase.BuildReceiptTextUseCase
import com.billsplitter.app.feature.receipt.domain.usecase.SaveMemoryUseCase
import com.billsplitter.app.core.backend.toUserMessage
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ReceiptStudioViewModel(
    observeBill: ObserveBillUseCase,
    private val calculateShares: CalculateSharesUseCase,
    observePro: ObserveProStateUseCase,
    private val buildText: BuildReceiptTextUseCase,
    private val source: ReceiptSource,
    private val saveMemory: SaveMemoryUseCase,
) : BaseViewModel<ReceiptStudioIntent, ReceiptStudioUiState, ReceiptStudioUiEffect>(ReceiptStudioUiState()) {

    init {
        viewModelScope.launch {
            // Group screens put their own data in ReceiptSource (R8); otherwise the solo bill is shown.
            combine(observeBill(), source.override) { bill, override ->
                override ?: ReceiptData(
                    lines = calculateShares(bill).map { ReceiptLine(it.person.name, it.total.format2()) },
                    total = calculateShares.totals(bill).total.format2(),
                    currency = bill.currency.ifBlank { "ج.م" },
                )
            }.collect { data -> setState { copy(data = data, caption = if (caption.isBlank()) source.caption.value else caption) } }
        }
        viewModelScope.launch { observePro().collect { p -> setState { copy(isPro = p.isPro) } } }
    }

    override fun onIntent(intent: ReceiptStudioIntent) {
        when (intent) {
            // Everyone can preview any theme; the lock is applied when sharing.
            is ReceiptStudioIntent.ThemeSelected -> setState { copy(theme = ReceiptThemes.byId(intent.id)) }
            is ReceiptStudioIntent.CaptionChanged -> setState { copy(caption = intent.text.take(60)) }
            is ReceiptStudioIntent.FontSelected -> setState { copy(style = style.copy(font = intent.value)) }
            is ReceiptStudioIntent.BackgroundSelected -> setState { copy(style = style.copy(background = intent.value)) }
            is ReceiptStudioIntent.PaperSelected -> setState { copy(style = style.copy(paper = intent.value)) }
            is ReceiptStudioIntent.StampSelected -> setState { copy(style = style.copy(stamp = intent.value)) }
            is ReceiptStudioIntent.MotionSelected -> setState { copy(style = style.copy(motion = intent.value), playKey = playKey + 1) }
            is ReceiptStudioIntent.WatermarkToggled -> setState { copy(style = style.copy(watermark = intent.show)) }
            ReceiptStudioIntent.ReplayClicked -> setState { copy(playKey = playKey + 1) }
            ReceiptStudioIntent.SaveMemoryClicked -> saveToMemories()
            ReceiptStudioIntent.MemoriesClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.ToMemories)
            ReceiptStudioIntent.ShareClicked -> share()
            ReceiptStudioIntent.UpgradeClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.ToPro)
            ReceiptStudioIntent.BackClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.NavigateBack)
        }
    }

    private fun saveToMemories() {
        val s = uiState.value
        if (!s.isPro) { sendEffect(ReceiptStudioUiEffect.Navigation.ToPro); return }
        viewModelScope.launch {
            saveMemory(s.caption.ifBlank { "فاتورة" }, s.theme, s.style, s.data, s.caption)
                .onSuccess { sendEffect(ReceiptStudioUiEffect.Ui.ShowMessage("اتحفظت في ذكرياتك ✨")) }
                .onFailure { e -> sendEffect(ReceiptStudioUiEffect.Ui.ShowMessage(e.toUserMessage())) }
        }
    }

    private fun share() {
        val s = uiState.value
        if (s.needsPro) { sendEffect(ReceiptStudioUiEffect.Navigation.ToPro); return }
        sendEffect(ReceiptStudioUiEffect.Ui.ShareText(buildText(s.data, s.theme, s.caption, watermark = !s.isPro || s.style.watermark)))
    }
}
