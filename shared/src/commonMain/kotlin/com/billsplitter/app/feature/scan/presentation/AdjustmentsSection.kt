/**
 * AdjustmentsSection — the "ظبط الفاتورة" card of the Review step (canvas › Review items + adjustments).
 *
 * - One white card titled "ظبط الفاتورة"; rows in canvas order: خدمة, ضريبة, توصيل, خصم (+ بقشيش, عربون).
 * - Each row: name, value caption (teal when on, "—" muted when empty), forest/lime switch. Tap the row to edit.
 * - Turning a row on while its value is 0 opens the editor; saving 0 shows the yellow "القيمة ٠ …" strip under the card.
 * - [AdjustmentDialog]: percent/amount mode (discount, tip), value field, Save / Cancel.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.presentation

import androidx.compose.ui.unit.sp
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
    AdjInfo(AdjustmentKind.Service, "🛎️", tr("خدمة", "Service")),
    AdjInfo(AdjustmentKind.Tax, "🧾", tr("ضريبة", "VAT")),
    AdjInfo(AdjustmentKind.Delivery, "🛵", tr("توصيل", "Delivery")),
    AdjInfo(AdjustmentKind.Discount, "🏷️", tr("خصم", "Discount")),
    AdjInfo(AdjustmentKind.Tip, "💛", tr("بقشيش", "Tip")),
    AdjInfo(AdjustmentKind.Deposit, "💵", tr("عربون", "Deposit")),
)

private fun Bill.caption(kind: AdjustmentKind, cur: String): String {
    fun Adjustment.text() = if (percent) "${value.toInputText()}%" else "${value.format2()} $cur"
    return when (kind) {
        AdjustmentKind.Tax -> if (vatRate > 0.0) "${vatRate.toInputText()}%" else "—"
        AdjustmentKind.Service -> if (serviceRate > 0.0) "${serviceRate.toInputText()}%" else "—"
        AdjustmentKind.Discount -> if (discount.value > 0.0) discount.text() else "—"
        AdjustmentKind.Delivery -> if (delivery.value > 0.0) delivery.text() else "—"
        AdjustmentKind.Tip -> if (tip.value > 0.0) tip.text() else "—"
        AdjustmentKind.Deposit -> if (deposit.value > 0.0) deposit.text() else "—"
    }
}

/**
 * Canvas "Review items + adjustments" › ظبط الفاتورة: one white card, a row per charge/discount with its value
 * (tap to customize) and a forest/lime switch. Turning one on with value 0 opens the editor (ViewModel shows the toast).
 */
@Composable
internal fun AdjustmentsSection(uiState: ScanUiState, cur: String, onIntent: (ScanIntent) -> Unit) {
    com.billsplitter.app.core.ui.SplitCard(gap = 0.dp) {
        Text(tr("ظبط الفاتورة", "Bill adjustments"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 4.dp))
        ADJUSTMENTS.forEach { info ->
            AdjustmentRow(
                title = info.title, caption = uiState.bill.caption(info.kind, cur), on = uiState.bill.isOn(info.kind),
                onToggle = { onIntent(ScanIntent.AdjustmentToggled(info.kind, it)) },
                onCustomize = { onIntent(ScanIntent.AdjustmentEditClicked(info.kind)) },
            )
        }
    }
    // Canvas: soft yellow note right under the card (instead of a snackbar).
    uiState.adjustmentHint?.let { hint ->
        Text(
            hint,
            style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF6B5310), lineHeight = 19.sp),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFBF3D6)).padding(horizontal = 14.dp, vertical = 10.dp),
        )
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
private fun AdjustmentRow(title: String, caption: String, on: Boolean, onToggle: (Boolean) -> Unit, onCustomize: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onCustomize).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(caption, style = MaterialTheme.typography.bodySmall.copy(color = if (on) AppColors.Green else AppColors.Text2, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        Switch(
            checked = on, onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedTrackColor = AppColors.Hero, checkedThumbColor = AppColors.Action, checkedBorderColor = AppColors.Hero,
                uncheckedTrackColor = AppColors.Border, uncheckedThumbColor = Color.White, uncheckedBorderColor = AppColors.Border,
            ),
        )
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
