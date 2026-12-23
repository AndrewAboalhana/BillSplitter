/**
 * ItemEditorSheet — fix an item the AI read wrong, or add one it missed (canvas › Groups › SplitItemEdit).
 *
 * Name, quantity stepper, price of one, live line total, delete. Saving never touches who is on the item.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.assign.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.StripKind
import com.billsplitter.app.feature.bill.domain.usecase.editedLinePrice
import com.billsplitter.app.feature.bill.domain.usecase.unitPriceText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ItemEditorSheet(editor: ItemEditor, currency: String, onIntent: (AssignIntent) -> Unit) {
    val item = editor.item
    ModalBottomSheet(onDismissRequest = { onIntent(AssignIntent.EditorDismissed) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = AppColors.Card) {
        var name by remember(item?.id) { mutableStateOf(item?.name.orEmpty()) }
        var price by remember(item?.id) { mutableStateOf(item?.unitPriceText().orEmpty()) }
        var qty by remember(item?.id) { mutableIntStateOf(item?.qty ?: 1) }
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (item == null) tr("ضيف صنف", "Add an item") else tr("عدّل الصنف", "Edit the item"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (item != null) Row(
                    Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { onIntent(AssignIntent.EditorDeleted) }.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconView(AppIcon.Trash, size = 17.dp, tint = AppColors.Red)
                    Text(tr("امسحه", "Delete"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Red, fontSize = 14.sp))
                }
            }
            LabeledField(tr("الاسم", "Name")) { AppField(name, { name = it.take(60) }, tr("اسم الصنف", "Item name"), Modifier.fillMaxWidth()) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) { LabeledField(tr("العدد", "Quantity")) { QtyStepper(qty) { qty = it } } }
                Box(Modifier.weight(1f)) {
                    LabeledField(if (qty > 1) tr("سعر الواحدة", "Price of one") else tr("السعر", "Price")) {
                        AppField(price, { price = it.take(10) }, "0", Modifier.fillMaxWidth(), KeyboardType.Decimal)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("إجمالي الصنف", "Item total"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), modifier = Modifier.weight(1f))
                Text("${editedLinePrice(item, price, qty).formatShort()} $currency", style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold))
            }
            if (editor.error != null) InfoStrip(editor.error, StripKind.Error)
            else if (item != null) InfoStrip(tr("اللي اخترتهم على الصنف هيفضلوا زي ما هم.", "Whoever you picked for this item stays on it."), StripKind.Success)
            PillButton(if (item == null) tr("ضيف الصنف", "Add the item") else tr("احفظ التعديل", "Save changes"), { onIntent(AssignIntent.EditorSaved(name, price, qty)) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun QtyStepper(qty: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).border(1.dp, AppColors.Border, RoundedCornerShape(16.dp)).padding(horizontal = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
    ) {
        Step("−", tr("قلّل", "Less"), qty > 1) { onChange(qty - 1) }
        Text("$qty", style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold))
        Step("+", tr("زوّد", "More"), qty < 99) { onChange(qty + 1) }
    }
}

@Composable
private fun Step(sign: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(AppColors.Bg3).clickable(enabled = enabled, role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(sign, style = MaterialTheme.typography.titleLarge, modifier = Modifier.alpha(if (enabled) 1f else 0.35f)) }
}
