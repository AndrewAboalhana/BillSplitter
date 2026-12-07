package com.billsplitter.app.feature.scan.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.lifecycle.viewModelScope
import com.billsplitter.app.core.base.BaseViewModel
import com.billsplitter.app.core.ui.toDoubleOrZero
import com.billsplitter.app.feature.bill.domain.usecase.AddItemUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ObserveBillUseCase
import com.billsplitter.app.feature.bill.domain.usecase.RemoveItemUseCase
import com.billsplitter.app.feature.bill.domain.usecase.ReplaceItemsUseCase
import com.billsplitter.app.feature.bill.domain.usecase.EnableManualEntryUseCase
import com.billsplitter.app.feature.bill.domain.usecase.CalculateSharesUseCase
import com.billsplitter.app.feature.bill.domain.usecase.UpdateAdjustmentUseCase
import com.billsplitter.app.feature.bill.domain.usecase.UpdateRatesUseCase
import com.billsplitter.app.core.backend.toUserMessage
import com.billsplitter.app.feature.auth.domain.usecase.EnsureGuestSessionUseCase
import com.billsplitter.app.feature.auth.domain.usecase.HasSessionUseCase
import com.billsplitter.app.feature.scan.domain.usecase.RefreshScanQuotaUseCase
import com.billsplitter.app.feature.scan.domain.usecase.ObserveScanQuotaUseCase
import com.billsplitter.app.feature.scan.domain.usecase.ScanReceiptUseCase
import com.billsplitter.app.feature.settings.domain.usecase.AcceptAiConsentUseCase
import com.billsplitter.app.feature.settings.domain.usecase.ObserveSettingsUseCase
import kotlinx.coroutines.launch

class ScanViewModel(
    private val observeBill: ObserveBillUseCase,
    private val observeSettings: ObserveSettingsUseCase,
    private val hasSession: HasSessionUseCase,
    private val ensureGuestSession: EnsureGuestSessionUseCase,
    private val refreshQuota: RefreshScanQuotaUseCase,
    private val observeQuota: ObserveScanQuotaUseCase,
    private val scanReceipt: ScanReceiptUseCase,
    private val replaceItems: ReplaceItemsUseCase,
    private val addItem: AddItemUseCase,
    private val enableManualEntry: EnableManualEntryUseCase,
    private val removeItem: RemoveItemUseCase,
    private val updateRates: UpdateRatesUseCase,
    private val updateAdjustment: UpdateAdjustmentUseCase,
    private val calculateShares: CalculateSharesUseCase,
    private val acceptAiConsent: AcceptAiConsentUseCase,
) : BaseViewModel<ScanIntent, ScanUiState, ScanUiEffect>(ScanUiState()) {

    private var pendingAfterConsent: ScanIntent? = null

    init {
        // Reactive over the shared repository: a "new bill" elsewhere resets this screen automatically.
        viewModelScope.launch {
            observeBill().collect { bill ->
                setState {
                    copy(
                        items = bill.items,
                        manualEntry = bill.manualEntry,
                        currency = bill.currency,
                        bill = bill,
                        totals = calculateShares.totals(bill),
                    )
                }
            }
        }
    }

    override fun onIntent(intent: ScanIntent) {
        when (intent) {
            ScanIntent.CameraClicked, ScanIntent.GalleryClicked -> requestPicker(intent)
            is ScanIntent.ImagePicked -> scan(intent.bytes)
            ScanIntent.EnterManuallyClicked -> { setState { copy(errorMessage = null) }; enableManualEntry() }
            ScanIntent.RetryClicked -> setState { copy(errorMessage = null) }
            is ScanIntent.AddItem -> add(intent.name, intent.priceText)
            is ScanIntent.ItemRemoved -> removeItem(intent.id)
            is ScanIntent.AdjustmentToggled -> updateAdjustment(intent.kind, on = intent.on)
            is ScanIntent.AdjustmentEditClicked -> setState { copy(editing = intent.kind) }
            ScanIntent.AdjustmentEditDismissed -> setState { copy(editing = null) }
            is ScanIntent.AdjustmentSaved -> {
                val value = intent.valueText.toDoubleOrZero().coerceAtLeast(0.0)
                updateAdjustment(intent.kind, on = value > 0.0, value = value, percent = intent.percent)
                setState { copy(editing = null) }
            }
            ScanIntent.ConsentAccepted -> {
                acceptAiConsent()
                setState { copy(showConsentDialog = false) }
                pendingAfterConsent?.let { requestPicker(it) }
                pendingAfterConsent = null
            }
            ScanIntent.ConsentDismissed -> {
                pendingAfterConsent = null
                setState { copy(showConsentDialog = false) }
            }
            ScanIntent.NextClicked -> next()
            ScanIntent.SettingsClicked -> sendEffect(ScanUiEffect.Navigation.ToSettings)
            ScanIntent.BackClicked -> sendEffect(ScanUiEffect.Navigation.NavigateBack)
        }
    }

    private fun requestPicker(source: ScanIntent) {
        val quota = observeQuota().value
        when {
            // No account needed: an anonymous guest session carries the same daily quota.
            !hasSession() -> startGuest(source)
            // The cached quota can be stale (reset server-side, new day, Pro upgrade): confirm with the server before blocking.
            quota?.exhausted == true -> verifyExhausted(source)
            !observeSettings().value.aiConsentGiven -> {
                pendingAfterConsent = source
                setState { copy(showConsentDialog = true) }
            }
            source == ScanIntent.CameraClicked -> sendEffect(ScanUiEffect.Ui.LaunchCamera)
            else -> sendEffect(ScanUiEffect.Ui.LaunchGallery)
        }
    }

    private fun verifyExhausted(source: ScanIntent) {
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null) }
            refreshQuota()
            setState { copy(isLoading = false) }
            val fresh = observeQuota().value
            if (fresh?.exhausted == true) setState {
                copy(errorMessage = tr("خلّصت الـ ${fresh.limit} مسحات بتوع النهارده — بيتجدد 12 بالليل (توقيت القاهرة). تقدر تدخل الأصناف يدوي", "You've used today's ${fresh.limit} scans — they reset at midnight (Cairo time). You can enter items manually"))
            } else requestPicker(source)
        }
    }

    private fun startGuest(source: ScanIntent) {
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null) }
            ensureGuestSession()
                .onSuccess {
                    refreshQuota()
                    setState { copy(isLoading = false) }
                    requestPicker(source)
                }
                .onFailure { e -> setState { copy(isLoading = false, errorMessage = e.toUserMessage()) } }
        }
    }

    private fun scan(bytes: ByteArray) {
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null) }
            scanReceipt(bytes)
                .onSuccess { result ->
                    replaceItems(result.items.map { it.name to it.price })
                    updateRates(result.serviceRate, result.vatRate, result.currency)
                    setState { copy(isLoading = false) }
                    sendEffect(
                        ScanUiEffect.Ui.ShowMessage(
                            if (result.items.isNotEmpty()) tr("✅ استخرج ${result.items.size} أصناف!", "✅ Found ${result.items.size} items!")
                            else tr("⚠️ ما لقيتش أصناف — أضف يدوياً", "⚠️ No items found — add them manually")
                        )
                    )
                    if (result.items.isEmpty()) enableManualEntry()
                }
                .onFailure { e ->
                    setState { copy(isLoading = false, errorMessage = e.message ?: "unknown error") }
                }
        }
    }

    private fun add(name: String, priceText: String) {
        val price = priceText.toDoubleOrZero()
        when {
            name.isBlank() -> sendEffect(ScanUiEffect.Ui.ShowMessage(tr("اكتب اسم الصنف", "Enter the item name")))
            priceText.isBlank() || price < 0 -> sendEffect(ScanUiEffect.Ui.ShowMessage(tr("أدخل سعر صحيح", "Enter a valid price")))
            else -> addItem(name, price)
        }
    }

    private fun next() {
        val valid = uiState.value.items.any { it.price > 0 }
        if (valid) sendEffect(ScanUiEffect.Navigation.ToPeople)
        else sendEffect(ScanUiEffect.Ui.ShowMessage(tr("أضف صنف واحد على الأقل وسعره", "Add at least one item with its price")))
    }
}
