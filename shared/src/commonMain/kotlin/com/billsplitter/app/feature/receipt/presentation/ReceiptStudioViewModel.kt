/**
 * ReceiptStudioViewModel
 *
 * Studio logic: reads ReceiptSource (bill / history / group), gates Pro looks on share, custom themes CRUD, save to memories, page back-stack.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import com.billsplitter.app.core.i18n.tr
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
import com.billsplitter.app.feature.receipt.domain.usecase.ListCustomThemesUseCase
import com.billsplitter.app.feature.receipt.domain.usecase.SaveCustomThemeUseCase
import com.billsplitter.app.feature.receipt.domain.usecase.DeleteCustomThemeUseCase
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.core.ui.nowMs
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
    private val listCustom: ListCustomThemesUseCase,
    private val saveCustom: SaveCustomThemeUseCase,
    private val deleteCustom: DeleteCustomThemeUseCase,
    private val getInstapay: com.billsplitter.app.feature.groups.domain.usecase.GetMyInstapayAddressUseCase,
    private val localFiles: com.billsplitter.app.core.platform.LocalFiles,
    private val ensurePro: com.billsplitter.app.feature.pro.domain.usecase.EnsureProUseCase,
) : BaseViewModel<ReceiptStudioIntent, ReceiptStudioUiState, ReceiptStudioUiEffect>(ReceiptStudioUiState()) {

    private var lastOverride: ReceiptData? = null

    init {
        refreshThemes()
        viewModelScope.launch {
            // Group screens put their own data in ReceiptSource (R8); otherwise the solo bill is shown.
            combine(observeBill(), source.override) { bill, override ->
                override ?: run {
                    val shares = calculateShares(bill)
                    val t = calculateShares.totals(bill)
                    val now = com.billsplitter.app.core.ui.nowMs()
                    ReceiptData(
                        lines = shares.map { s -> ReceiptLine(s.person.name, s.total.format2(), s.lines.map { l -> if (l.units > 1) "${l.name} ×${l.units}" else l.name }.distinct().take(3).joinToString(" · ")) },
                        total = t.total.format2(),
                        currency = bill.currency.ifBlank { tr("ج.م", "EGP") },
                        title = bill.merchant.trim(),
                        meta = tr("${com.billsplitter.app.feature.receipt.domain.model.receiptTime(now)} · ${bill.people.size} أشخاص", "${com.billsplitter.app.feature.receipt.domain.model.receiptTime(now)} · ${bill.people.size} people"),
                        number = com.billsplitter.app.feature.receipt.domain.model.receiptNumber(now),
                        summary = buildList {
                            add(ReceiptLine(tr("المجموع", "Subtotal"), t.net.format2()))
                            if (t.service + t.vat > 0.005) add(ReceiptLine(tr("خدمة + ضريبة", "Service + VAT"), (t.service + t.vat).format2()))
                            if (t.delivery > 0.005) add(ReceiptLine(tr("توصيل", "Delivery"), t.delivery.format2()))
                            if (t.discount > 0.005) add(ReceiptLine(tr("خصم", "Discount"), "− " + t.discount.format2()))
                        },
                    )
                }
            }.collect { data ->
                // A new source (history entry, group) brings its own caption; plain bill edits keep what the user typed.
                val sourceChanged = source.override.value !== lastOverride
                lastOverride = source.override.value
                setState { copy(data = data, caption = if (sourceChanged) source.caption.value else caption) }
            }
        }
        viewModelScope.launch { observePro().collect { p -> setState { copy(isPro = p.isPro) } } }
        viewModelScope.launch { getInstapay().onSuccess { a -> setState { copy(instapayAddress = a.trim()) } } }
    }

    override fun onIntent(intent: ReceiptStudioIntent) {
        when (intent) {
            // Everyone can preview any theme; the lock is applied when sharing.
            // Look in the full list (built-ins + the user's custom themes), not only the built-in catalog.
            is ReceiptStudioIntent.ThemeSelected -> setState { copy(theme = themes.firstOrNull { it.id == intent.id } ?: ReceiptThemes.byId(intent.id)) }
            is ReceiptStudioIntent.CaptionChanged -> setState { copy(caption = intent.text.take(60)) }
            is ReceiptStudioIntent.FontSelected -> setState { copy(style = style.copy(font = intent.value)) }
            is ReceiptStudioIntent.BackgroundSelected ->
                if (intent.value == com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground.Photo && uiState.value.photo == null) sendEffect(ReceiptStudioUiEffect.Ui.PickPhoto)
                else setState { copy(style = style.copy(background = intent.value)) }
            is ReceiptStudioIntent.PhotoPicked -> setState { copy(photo = intent.bytes, style = style.copy(background = com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground.Photo)) }
            ReceiptStudioIntent.ChangePhotoClicked -> sendEffect(ReceiptStudioUiEffect.Ui.PickPhoto)
            is ReceiptStudioIntent.SignatureSaved -> setState {
                copy(style = style.copy(signature = com.billsplitter.app.feature.receipt.domain.model.Signature.of(intent.strokes)), page = StudioPage.Customize)
            }
            ReceiptStudioIntent.InstapayToggled -> {
                val s = uiState.value
                when {
                    s.style.instapayQr -> setState { copy(style = style.copy(instapayQr = false)) }
                    s.instapayAddress.isBlank() -> sendEffect(ReceiptStudioUiEffect.Ui.ShowMessage(tr("ضيف عنوان إنستاباي من حسابي الأول", "Add your InstaPay address in Account first")))
                    else -> setState { copy(style = style.copy(instapayQr = true, instapayAddress = s.instapayAddress)) }
                }
            }
            is ReceiptStudioIntent.StickerToggled -> setState {
                val cur = style.stickers
                val next = if (intent.emoji in cur) cur - intent.emoji else if (cur.size < com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle.MAX_STICKERS) cur + intent.emoji else cur
                copy(style = style.copy(stickers = next), playKey = playKey + 1)
            }
            is ReceiptStudioIntent.PaperSelected -> setState { copy(style = style.copy(paper = intent.value)) }
            is ReceiptStudioIntent.StampSelected -> setState { copy(style = style.copy(stamp = intent.value)) }
            is ReceiptStudioIntent.MotionSelected -> setState { copy(style = style.copy(motion = intent.value), playKey = playKey + 1) }
            is ReceiptStudioIntent.WatermarkToggled -> setState { copy(style = style.copy(watermark = intent.show)) }
            ReceiptStudioIntent.ReplayClicked -> setState { copy(playKey = playKey + 1) }
            is ReceiptStudioIntent.StampTextChanged -> setState { copy(style = style.copy(stampText = intent.text.take(30))) }
            ReceiptStudioIntent.NewThemeClicked -> withPro { setState { copy(editor = ThemeEditor()) } }
            ReceiptStudioIntent.EditThemeClicked -> {
                // Start from the selected theme's look; saving creates a new custom theme (built-in themes stay untouched).
                val t = uiState.value.theme
                withPro { setState { copy(editor = ThemeEditor(name = (t.label + tr(" (معدّل)", " (edited)")).take(20), paper = t.paper, ink = t.ink, accent = t.accent, emojis = t.emojis.joinToString(" "), stamp = t.stamp)) } }
            }
            ReceiptStudioIntent.EditorCancelled -> setState { copy(editor = null) }
            is ReceiptStudioIntent.EditorName -> editor { copy(name = intent.v.take(20)) }
            is ReceiptStudioIntent.EditorPaper -> editor { copy(paper = intent.v) }
            is ReceiptStudioIntent.EditorInk -> editor { copy(ink = intent.v) }
            is ReceiptStudioIntent.EditorAccent -> editor { copy(accent = intent.v) }
            is ReceiptStudioIntent.EditorEmojis -> editor { copy(emojis = intent.v.take(12)) }
            is ReceiptStudioIntent.EditorStamp -> editor { copy(stamp = intent.v.take(30)) }
            ReceiptStudioIntent.EditorSaved -> saveEditor()
            ReceiptStudioIntent.DeleteThemeClicked -> {
                val t = uiState.value.theme
                if (t.custom) { deleteCustom(t.id); setState { copy(theme = ReceiptThemes.default) }; refreshThemes() }
            }
            ReceiptStudioIntent.SaveMemoryClicked -> saveToMemories()
            ReceiptStudioIntent.MemoriesClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.ToMemories)
            ReceiptStudioIntent.ShareClicked -> share()
            ReceiptStudioIntent.UpgradeClicked -> sendEffect(ReceiptStudioUiEffect.Navigation.ToPro)
            is ReceiptStudioIntent.PageOpened -> setState { copy(page = intent.page) }
            is ReceiptStudioIntent.LayoutChanged -> setState { copy(style = style.copy(layout = intent.layout)) }
            // Back peels one layer: editor → sub-page → studio → leave.
            ReceiptStudioIntent.BackClicked -> when {
                uiState.value.editor != null -> setState { copy(editor = null) }
                uiState.value.page == StudioPage.Signature || uiState.value.page == StudioPage.Stickers -> setState { copy(page = StudioPage.Customize) }
                uiState.value.page != StudioPage.Main -> setState { copy(page = StudioPage.Main) }
                else -> sendEffect(ReceiptStudioUiEffect.Navigation.NavigateBack)
            }
        }
    }

    private fun refreshThemes() = setState { copy(themes = ReceiptThemes.all + listCustom()) }

    /** Run [block] if the user is Pro (asking the server first when it hasn't answered yet), else open the paywall. */
    private fun withPro(block: () -> Unit) {
        if (uiState.value.isPro) { block(); return }
        viewModelScope.launch { if (ensurePro()) block() else sendEffect(ReceiptStudioUiEffect.Navigation.ToPro) }
    }

    private fun editor(block: ThemeEditor.() -> ThemeEditor) = setState { copy(editor = editor?.block()) }

    private fun saveEditor() {
        val e = uiState.value.editor ?: return
        withPro { saveEditorAsPro(e) }
    }

    private fun saveEditorAsPro(e: ThemeEditor) {
        val theme = ReceiptTheme(
            id = "c" + nowMs(), nameAr = e.name.trim().ifBlank { tr("ثيمي", "My theme") }, paper = e.paper, ink = e.ink, accent = e.accent,
            emojis = e.emojis.trim().split(' ').filter { it.isNotBlank() }.ifEmpty { if (e.emojis.isNotBlank()) listOf(e.emojis.trim()) else emptyList() },
            stamp = e.stamp.trim().ifBlank { tr("تم الدفع", "PAID") }, pro = true, custom = true,
        )
        saveCustom(theme)
        setState { copy(editor = null, theme = theme) }
        refreshThemes()
    }

    private fun saveToMemories() = withPro {
        val s = uiState.value
        viewModelScope.launch {
            // Title: shop / group name first, then the caption.
            saveMemory(s.data.title.ifBlank { s.caption.ifBlank { tr("فاتورة", "Receipt") } }, s.theme, s.style, s.data, s.caption)
                .onSuccess { id ->
                    // The photo never leaves the phone: keep it next to the memory id on this device.
                    val photo = s.photo
                    if (photo != null && s.style.background == com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground.Photo) localFiles.write(memoryPhotoName(id), photo)
                    sendEffect(ReceiptStudioUiEffect.Ui.ShowMessage(tr("اتحفظت في ذكرياتك ✨", "Saved to your memories ✨")))
                }
                .onFailure { e -> sendEffect(ReceiptStudioUiEffect.Ui.ShowMessage(e.toUserMessage())) }
        }
    }

    private fun share() {
        val s = uiState.value
        if (s.needsPro) { withPro { sendEffect(ReceiptStudioUiEffect.Ui.ShareText(buildText(s.data, s.theme, s.caption, watermark = s.style.watermark, stampText = s.style.stampText))) }; return }
        sendEffect(ReceiptStudioUiEffect.Ui.ShareText(buildText(s.data, s.theme, s.caption, watermark = !s.isPro || s.style.watermark, stampText = s.style.stampText)))
    }
}

/** Device-only file name of a memory's background photo. */
fun memoryPhotoName(memoryId: String) = "memory-$memoryId.jpg"
