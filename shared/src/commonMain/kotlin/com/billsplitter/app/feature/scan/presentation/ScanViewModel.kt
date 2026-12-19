/**
 * ScanViewModel
 *
 * Created by Andrew Abo Alhana — AA
 */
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
    private val remoteConfig: com.billsplitter.app.feature.update.domain.usecase.ObserveRemoteConfigUseCase,
    private val observeBill: ObserveBillUseCase,
    private val observeSettings: ObserveSettingsUseCase,
    private val hasSession: HasSessionUseCase,
    private val ensureGuestSession: EnsureGuestSessionUseCase,
    private val refreshQuota: RefreshScanQuotaUseCase,
    private val observeQuota: ObserveScanQuotaUseCase,
    private val scanReceipt: ScanReceiptUseCase,
    private val replaceItems: ReplaceItemsUseCase,
    private val addItem: AddItemUseCase,
    private val updateItem: com.billsplitter.app.feature.bill.domain.usecase.UpdateItemUseCase,
    private val enableManualEntry: EnableManualEntryUseCase,
    private val removeItem: RemoveItemUseCase,
    private val applyDetected: com.billsplitter.app.feature.bill.domain.usecase.ApplyDetectedAdjustmentsUseCase,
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
            ScanIntent.CameraClicked, ScanIntent.GalleryClicked ->
                // Server switch (app_config.flags.scan): scanning can be paused without an app update.
                if (!remoteConfig.isOn(com.billsplitter.app.feature.update.domain.model.Flags.SCAN)) sendEffect(ScanUiEffect.Ui.ShowMessage(tr("المسح متوقف مؤقتاً — تقدر تدخل الأصناف يدوي", "Scanning is paused for now — you can enter items manually")))
                else requestPicker(intent)
            is ScanIntent.ImagePicked -> scan(intent.bytes)
            ScanIntent.ProClicked -> sendEffect(ScanUiEffect.Navigation.ToPro)
            ScanIntent.EnterManuallyClicked -> { setState { copy(errorMessage = null, limitReached = false) }; enableManualEntry() }
            ScanIntent.RetryClicked -> setState { copy(errorMessage = null, limitReached = false) }
            is ScanIntent.AddItem -> add(intent.name, intent.priceText)
            is ScanIntent.ItemRemoved -> removeItem(intent.id)
            is ScanIntent.ItemEdited -> edit(intent.id, intent.name, intent.priceText, intent.qty)
            is ScanIntent.AdjustmentToggled -> { setState { copy(adjustmentHint = null) }; toggleAdjustment(intent.kind, intent.on) }
            is ScanIntent.AdjustmentEditClicked -> setState { copy(editing = intent.kind) }
            ScanIntent.AdjustmentEditDismissed -> setState { copy(editing = null) }
            is ScanIntent.AdjustmentSaved -> {
                val value = intent.valueText.toDoubleOrZero().coerceAtLeast(0.0)
                updateAdjustment(intent.kind, on = value > 0.0, value = value, percent = intent.percent)
                setState {
                    copy(
                        editing = null,
                        adjustmentHint = if (value <= 0.0) tr("القيمة ٠ — ${adjustmentTitle(intent.kind)} مقفول. اكتب قيمة أكبر من صفر علشان يتفعّل.", "Value is 0 — ${adjustmentTitle(intent.kind)} stays off. Enter a value above zero to turn it on.") else null,
                    )
                }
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
                copy(limitReached = true, quotaLimit = fresh.limit, errorMessage = tr("خلّصت الـ ${fresh.limit} مسحات بتوع النهارده — بيتجدد 12 بالليل (توقيت القاهرة). تقدر تدخل الأصناف يدوي", "You've used today's ${fresh.limit} scans — they reset at midnight (Cairo time). You can enter items manually"))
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

    /** Switching on something without a value would change nothing, so open its editor and say why instead of a dead switch. */
    private fun toggleAdjustment(kind: com.billsplitter.app.feature.bill.domain.model.AdjustmentKind, on: Boolean) {
        if (on && uiState.value.bill.valueOf(kind) <= 0.0) {
            setState { copy(editing = kind) }
            sendEffect(ScanUiEffect.Ui.ShowMessage(tr("اكتب قيمة ${adjustmentTitle(kind)} الأول — هتتفعّل أول ما تحفظ", "Enter a value for ${adjustmentTitle(kind)} first — it turns on once you save")))
        } else updateAdjustment(kind, on = on)
    }

    private fun adjustmentTitle(kind: com.billsplitter.app.feature.bill.domain.model.AdjustmentKind) = when (kind) {
        com.billsplitter.app.feature.bill.domain.model.AdjustmentKind.Tax -> tr("الضريبة", "VAT")
        com.billsplitter.app.feature.bill.domain.model.AdjustmentKind.Service -> tr("الخدمة", "Service")
        com.billsplitter.app.feature.bill.domain.model.AdjustmentKind.Discount -> tr("الخصم", "Discount")
        com.billsplitter.app.feature.bill.domain.model.AdjustmentKind.Delivery -> tr("التوصيل", "Delivery")
        com.billsplitter.app.feature.bill.domain.model.AdjustmentKind.Tip -> tr("البقشيش", "Tip")
        com.billsplitter.app.feature.bill.domain.model.AdjustmentKind.Deposit -> tr("العربون", "Deposit")
    }

    private fun scan(bytes: ByteArray) {
        viewModelScope.launch {
            setState { copy(isLoading = true, errorMessage = null) }
            scanReceipt(bytes)
                .onSuccess { result ->
                    replaceItems(result.items.map { it.name to it.price }, result.items.map { it.qty })
                    applyDetected(result.toDetected())
                    setState { copy(isLoading = false) }
                    sendEffect(
                        ScanUiEffect.Ui.ShowMessage(
                            if (result.items.isNotEmpty()) {
                                val found = result.toDetected().foundNames
                                tr("✅ استخرج ${result.items.size} أصناف", "✅ Found ${result.items.size} items") + if (found.isEmpty()) "!" else tr(" + اكتشف: ${found.joinToString(" و")} — تقدر تعدّلهم", " + detected: ${found.joinToString(" and ")} — you can edit them")
                            }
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

    private fun edit(id: String, name: String, priceText: String, qty: Int) {
        val price = priceText.toDoubleOrZero()
        when {
            name.isBlank() -> sendEffect(ScanUiEffect.Ui.ShowMessage(tr("اكتب اسم الصنف", "Enter the item name")))
            priceText.isBlank() || price < 0 -> sendEffect(ScanUiEffect.Ui.ShowMessage(tr("أدخل سعر صحيح", "Enter a valid price")))
            else -> updateItem(id, name.trim(), price, qty)
        }
    }

    private fun next() {
        val valid = uiState.value.items.any { it.price > 0 }
        if (valid) sendEffect(ScanUiEffect.Navigation.ToPeople)
        else sendEffect(ScanUiEffect.Ui.ShowMessage(tr("أضف صنف واحد على الأقل وسعره", "Add at least one item with its price")))
    }
}
