/**
 * AssignScreen — "مين أكل إيه؟" (canvas "Split — New Identity" › Assign).
 *
 * - Top bar: back circle + title; muted hint "اختار شخص ودوس على أصنافه.".
 * - People strip: 48dp initial avatars (lime / mint / peach / blue), forest 2.5dp ring on the selected person, name below.
 * - Item cards (white, 20dp radius): check square (lime + ✓ when the selected person has it, grey otherwise),
 *   item name, overlapping 22dp initials of everyone sharing it — or coral "مش متوزّع" — and the price.
 *   The selected person's items get a 2dp forest border. Tap toggles the item for the selected person.
 * - Progress bar + "اتوزّع X من Y".
 * - Bottom: ghost "قسّم على الكل" beside lime "التالي" (one line each).
 * Group mode (expense "بالأصناف"): [GroupItemSplitContent] — canvas "Group: split by items".
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.assign.presentation

import androidx.compose.foundation.layout.offset
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.AppIcon
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.PersonChip
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.feature.bill.domain.model.Bill
import com.billsplitter.app.feature.bill.domain.model.BillItem
import com.billsplitter.app.feature.bill.domain.model.Person
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import com.billsplitter.app.core.ui.ItemRowCard
import com.billsplitter.app.core.ui.PersonPill
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.StepProgress
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AssignScreen(
    /** Opened from a group expense "بالأصناف": canvas "Group: split by items" layout. */
    groupMode: Boolean = false,
    onNavigateBack: () -> Unit,
    onNavigateToSummary: () -> Unit,
    viewModel: AssignViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            AssignUiEffect.Navigation.NavigateBack -> onNavigateBack()
            AssignUiEffect.Navigation.ToSummary -> onNavigateToSummary()
            is AssignUiEffect.Ui.ShowMessage -> Unit
        }
    }

    if (groupMode) GroupItemSplitContent(uiState, snackbar, viewModel::onIntent) else AssignContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun AssignContent(uiState: AssignUiState, snackbar: SnackbarHostState, onIntent: (AssignIntent) -> Unit) {
    val bill = uiState.bill
    val indexOf = bill.people.withIndex().associate { (i, p) -> p.id to i }
    StepScaffold(
        snackbar = snackbar,
        title = tr("مين أكل إيه؟", "Who ate what?"),
        subtitle = tr("اختار شخص ودوس على أصنافه.", "Pick a person and tap their items."),
        topBack = { onIntent(AssignIntent.BackClicked) },
        bottomLabel = tr("التالي", "Next"),
        onBottomClick = { onIntent(AssignIntent.NextClicked) },
        onBack = { onIntent(AssignIntent.SplitAllClicked) },
        secondaryLabel = tr("قسّم على الكل", "Split evenly"),
        secondaryBeside = true,
    ) {
        val total = bill.items.size
        val done = bill.assignedCount
        // 1. People strip: 48dp initial avatars, forest ring on the selected one, name underneath.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = if (bill.people.size <= 4) Arrangement.SpaceBetween else Arrangement.spacedBy(14.dp),
        ) {
            bill.people.forEachIndexed { i, p ->
                val selected = p.id == uiState.activePersonId
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp)).clickable { onIntent(AssignIntent.PersonSelected(p.id)) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.border(2.5.dp, if (selected) AppColors.Hero else Color.Transparent, CircleShape).padding(3.dp)) {
                        Initial(p.name, i, 48.dp, 19.sp)
                    }
                    Text(p.name, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1)
                }
            }
        }
        // 2. Items: white cards; forest 2dp border + lime check when the selected person has the item.
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            bill.items.forEach { item ->
                val who = bill.assignments[item.id].orEmpty()
                val mine = uiState.activePersonId in who
                val border by androidx.compose.animation.animateColorAsState(if (mine) AppColors.Hero else Color.Transparent, label = "itemBorder")
                val checkBg by androidx.compose.animation.animateColorAsState(if (mine) AppColors.Action else AppColors.Border.copy(alpha = 0.5f), label = "check")
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Card)
                        .border(2.dp, border, RoundedCornerShape(20.dp))
                        .clickable { onIntent(AssignIntent.ItemClicked(item.id)) }.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(checkBg), contentAlignment = Alignment.Center) {
                        androidx.compose.animation.AnimatedVisibility(mine, enter = androidx.compose.animation.scaleIn() + androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut()) {
                            AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.OnAction)
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp))
                        if (who.isEmpty()) {
                            Text(tr("مش متوزّع", "Not assigned"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnPeach, fontWeight = FontWeight.SemiBold))
                        } else {
                            // Overlapping 22dp initials of everyone sharing this item.
                            Row {
                                // Each sharer in their own tint (same cycle as the strip), white 2dp ring, overlapping.
                                bill.people.withIndex().filter { it.value.id in who }.forEachIndexed { k, (pi, p) ->
                                    Box(Modifier.offset(x = (-6 * k).dp).size(22.dp).clip(CircleShape).background(AppColors.Card).padding(2.dp)) {
                                        Initial(p.name, pi, 18.dp, 9.sp)
                                    }
                                }
                            }
                        }
                    }
                    Text(item.price.formatShort(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
        // 3. Progress: teal bar + "اتوزّع X من Y".
        StepProgress(tr("اتوزّع $done من $total", "Assigned $done of $total"), if (total == 0) 0f else done.toFloat() / total)
    }
}

/**
 * Canvas "Group: split by items" ("وزّع الأصناف"): one white card of items — name, price, and a row of 28dp member
 * initials that toggle that member on the item (tinted = on, grey = off); a "كل واحد عليه" card with each member's
 * total (service/VAT included, caption shows the rates); bottom "تمام" returns the per-member amounts to the form.
 */
@Composable
private fun GroupItemSplitContent(uiState: AssignUiState, snackbar: SnackbarHostState, onIntent: (AssignIntent) -> Unit) {
    val bill = uiState.bill
    val done = bill.assignedCount
    StepScaffold(
        snackbar = snackbar,
        title = tr("وزّع الأصناف", "Split the items"),
        topBack = { onIntent(AssignIntent.BackClicked) },
        bottomLabel = tr("تمام", "Done"),
        bottomEnabled = bill.items.isNotEmpty() && done == bill.items.size,
        onBottomClick = { onIntent(AssignIntent.NextClicked) },
    ) {
        com.billsplitter.app.core.ui.SplitCard(gap = 0.dp, padding = 16.dp) {
            bill.items.forEachIndexed { i, item ->
                if (i > 0) com.billsplitter.app.core.ui.RowDivider()
                val who = bill.assignments[item.id].orEmpty()
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp))
                        Text("${item.price.formatShort()} ${com.billsplitter.app.core.ui.currencyLabel(bill.currency)}", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        bill.people.forEachIndexed { pi, p ->
                            val on = p.id in who
                            Box(Modifier.clip(CircleShape).clickable { onIntent(AssignIntent.ItemPersonToggled(item.id, p.id)) }) {
                                if (on) Initial(p.name, pi, 28.dp, 12.sp)
                                else Box(Modifier.size(28.dp).clip(CircleShape).background(AppColors.Bg3), contentAlignment = Alignment.Center) {
                                    Text(p.name.trim().take(1), style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFA4ADA7), fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                                }
                            }
                        }
                    }
                }
            }
        }
        com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
            Row(Modifier.fillMaxWidth()) {
                Text(tr("كل واحد عليه", "Each owes"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                val rates = buildList {
                    if (bill.effectiveServiceRate > 0) add(tr("خدمة ${bill.effectiveServiceRate.formatShort()}٪", "service ${bill.effectiveServiceRate.formatShort()}%"))
                    if (bill.effectiveVatRate > 0) add(tr("ضريبة ${bill.effectiveVatRate.formatShort()}٪", "VAT ${bill.effectiveVatRate.formatShort()}%"))
                }
                if (rates.isNotEmpty()) Text(tr("شامل ", "Incl. ") + rates.joinToString(tr(" و", " & ")), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                bill.people.forEachIndexed { pi, p ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Initial(p.name, pi, 36.dp, 14.sp)
                        Text((uiState.shares[p.id] ?: 0.0).formatShort(), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
        if (done < bill.items.size) com.billsplitter.app.core.ui.InfoStrip(
            tr("فاضل ${bill.items.size - done} أصناف من غير ناس", "${bill.items.size - done} items still have nobody"),
            com.billsplitter.app.core.ui.StripKind.Warning,
        )
    }
}

/** Whole number when it has no fraction ("185"), two decimals otherwise. */
private fun Double.formatShort(): String = if (this % 1.0 == 0.0) toLong().toString() else format2()

/** Initial-letter avatar with the canvas tint cycle (lime, mint, peach, blue). */
@Composable
private fun Initial(name: String, index: Int, size: androidx.compose.ui.unit.Dp, font: androidx.compose.ui.unit.TextUnit) {
    val (bg, fg) = when (index % 4) {
        0 -> AppColors.Action to AppColors.OnAction
        1 -> AppColors.Mint to AppColors.OnMint
        2 -> AppColors.Peach to AppColors.OnPeach
        else -> Color(0xFFE6ECF7) to Color(0xFF2B4C7E)
    }
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(name.trim().take(1), style = MaterialTheme.typography.titleMedium.copy(color = fg, fontSize = font, fontWeight = FontWeight.SemiBold))
    }
}

private val previewBill = Bill(
    items = listOf(BillItem("i0", tr("برجر كلاسيك", "Classic burger"), 185.0), BillItem("i1", tr("بيتزا مارجريتا", "Margherita pizza"), 160.0), BillItem("i2", tr("عصير برتقال", "Orange juice"), 45.0)),
    people = listOf(Person("p0", tr("أحمد", "Ahmed"), "😊", 0), Person("p1", tr("سارة", "Sara"), "😎", 1), Person("p2", tr("كريم", "Karim"), "🤩", 2)),
    assignments = mapOf("i0" to setOf("p0", "p1"), "i1" to setOf("p2")),
    currency = tr("ج.م", "EGP"),
)

@Preview
@Composable
private fun AssignPreview() {
    AppTheme { AssignContent(AssignUiState(bill = previewBill), remember { SnackbarHostState() }) {} }
}
