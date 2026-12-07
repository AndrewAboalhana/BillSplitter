package com.billsplitter.app.feature.scan.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.toInputText
import com.billsplitter.app.feature.bill.domain.model.Adjustment
import com.billsplitter.app.feature.bill.domain.model.AdjustmentKind
import com.billsplitter.app.feature.bill.domain.model.Bill

private data class AdjInfo(val kind: AdjustmentKind, val emoji: String, val title: String)

private val ADJUSTMENTS = listOf(
    AdjInfo(AdjustmentKind.Tax, "🧾", tr("الضريبة", "VAT")),
    AdjInfo(AdjustmentKind.Service, "🛎️", tr("الخدمة", "Service")),
    AdjInfo(AdjustmentKind.Delivery, "🛵", tr("التوصيل", "Delivery")),
    AdjInfo(AdjustmentKind.Discount, "🏷️", tr("الخصم", "Discount")),
    AdjInfo(AdjustmentKind.Tip, "💛", tr("البقشيش", "Tip")),
    AdjInfo(AdjustmentKind.Deposit, "💵", tr("العربون", "Deposit")),
)

private fun Bill.isOn(kind: AdjustmentKind) = when (kind) {
    AdjustmentKind.Tax -> vatOn && vatRate > 0.0
    AdjustmentKind.Service -> serviceOn && serviceRate > 0.0
    AdjustmentKind.Discount -> discount.on
    AdjustmentKind.Delivery -> delivery.on
    AdjustmentKind.Tip -> tip.on
    AdjustmentKind.Deposit -> deposit.on
}

private fun Bill.caption(kind: AdjustmentKind, cur: String): String {
    fun Adjustment.text() = if (percent) "${value.toInputText()}%" else "${value.format2()} $cur"
    return when (kind) {
        AdjustmentKind.Tax -> if (vatRate > 0.0) "${vatRate.toInputText()}%" else tr("غير مضافة", "Not added")
        AdjustmentKind.Service -> if (serviceRate > 0.0) "${serviceRate.toInputText()}%" else tr("غير مضافة", "Not added")
        AdjustmentKind.Discount -> if (discount.value > 0.0) discount.text() else tr("غير مضاف", "Not added")
        AdjustmentKind.Delivery -> if (delivery.value > 0.0) delivery.text() else tr("غير مضاف", "Not added")
        AdjustmentKind.Tip -> if (tip.value > 0.0) tip.text() else tr("غير مضاف", "Not added")
        AdjustmentKind.Deposit -> if (deposit.value > 0.0) deposit.text() else tr("غير مضاف", "Not added")
    }
}

/** "تعديلات الفاتورة": each extra charge/discount can be switched on or off and customized after the items are scanned. */
@Composable
internal fun AdjustmentsSection(uiState: ScanUiState, cur: String, onIntent: (ScanIntent) -> Unit) {
    Text(tr("تعديلات الفاتورة", "Bill adjustments"), style = MaterialTheme.typography.titleMedium)
    ADJUSTMENTS.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { info ->
                AdjustmentCard(
                    emoji = info.emoji, title = info.title, caption = uiState.bill.caption(info.kind, cur),
                    on = uiState.bill.isOn(info.kind),
                    onToggle = { onIntent(ScanIntent.AdjustmentToggled(info.kind, it)) },
                    onCustomize = { onIntent(ScanIntent.AdjustmentEditClicked(info.kind)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    uiState.editing?.let { kind ->
        AdjustmentDialog(
            title = ADJUSTMENTS.first { it.kind == kind }.title, kind = kind, bill = uiState.bill, cur = cur,
            onSave = { text, percent -> onIntent(ScanIntent.AdjustmentSaved(kind, text, percent)) },
            onDismiss = { onIntent(ScanIntent.AdjustmentEditDismissed) },
        )
    }
}

@Composable
private fun AdjustmentCard(
    emoji: String, title: String, caption: String, on: Boolean,
    onToggle: (Boolean) -> Unit, onCustomize: () -> Unit, modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(modifier.clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, if (on) AppColors.Gold else AppColors.Border), shape)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(emoji, style = MaterialTheme.typography.titleLarge)
                Switch(
                    checked = on, onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = AppColors.Gold, checkedThumbColor = Color.White, checkedBorderColor = AppColors.Gold,
                        uncheckedTrackColor = AppColors.Border, uncheckedThumbColor = Color.White, uncheckedBorderColor = AppColors.Border,
                    ),
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(caption, style = MaterialTheme.typography.bodySmall)
        }
        Row(
            Modifier.fillMaxWidth().background(AppColors.Mint).clickable(onClick = onCustomize).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(tr("تخصيص", "Customize"), style = MaterialTheme.typography.titleMedium)
            AppIconView(AppIcon.Sliders, size = 18.dp, tint = AppColors.Text2)
        }
    }
}

@Composable
private fun AdjustmentDialog(title: String, kind: AdjustmentKind, bill: Bill, cur: String, onSave: (String, Boolean) -> Unit, onDismiss: () -> Unit) {
    val canChooseMode = kind == AdjustmentKind.Discount || kind == AdjustmentKind.Tip
    val current: Adjustment? = when (kind) {
        AdjustmentKind.Discount -> bill.discount
        AdjustmentKind.Tip -> bill.tip
        else -> null
    }
    val initialValue = when (kind) {
        AdjustmentKind.Tax -> bill.vatRate
        AdjustmentKind.Service -> bill.serviceRate
        AdjustmentKind.Delivery -> bill.delivery.value
        AdjustmentKind.Deposit -> bill.deposit.value
        else -> current?.value ?: 0.0
    }
    var text by remember { mutableStateOf(if (initialValue > 0.0) initialValue.toInputText() else "") }
    var percent by remember { mutableStateOf(current?.percent ?: (kind == AdjustmentKind.Tax || kind == AdjustmentKind.Service)) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(tr("تخصيص: $title", "Customize: $title"), style = MaterialTheme.typography.titleLarge)
            if (canChooseMode) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { ModePill(tr("نسبة %", "Percent %"), percent) { percent = true } }
                    Box(Modifier.weight(1f)) { ModePill(tr("مبلغ", "Amount"), !percent) { percent = false } }
                }
            }
            AppField(text, { text = it }, if (percent) tr("النسبة %", "Percent %") else tr("المبلغ", "Amount"), Modifier.fillMaxWidth(), KeyboardType.Decimal, textAlign = TextAlign.Center)
            GoldButton(tr("حفظ", "Save"), { onSave(text, percent) }, Modifier.fillMaxWidth())
            GhostButton(tr("إلغاء", "Cancel"), onDismiss, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ModePill(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) GoldButton(label, onClick, Modifier.fillMaxWidth()) else GhostButton(label, onClick, Modifier.fillMaxWidth())
}
