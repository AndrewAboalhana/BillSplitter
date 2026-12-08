/**
 * AddExpenseScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.PersonPill
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.clickableNoRipple
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.core.ui.toCentsOrZero
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.domain.usecase.SplitEquallyUseCase
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AddExpenseScreen(
    onNavigateBack: () -> Unit,
    onNavigateToScan: () -> Unit,
    viewModel: AddExpenseViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.onIntent(AddExpenseIntent.Started) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            AddExpenseUiEffect.Navigation.NavigateBack -> onNavigateBack()
            AddExpenseUiEffect.Navigation.ToScan -> onNavigateToScan()
        }
    }

    AddExpenseContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Text2), modifier = Modifier.fillMaxWidth())
}

@Composable
private fun AddExpenseContent(uiState: AddExpenseUiState, snackbar: SnackbarHostState, onIntent: (AddExpenseIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar,
        title = tr("مصروف جديد", "New expense"),
                bottomLabel = if (uiState.isSaving) tr("جاري الحفظ...", "Saving...") else tr("احفظ المصروف", "Save expense"),
        bottomEnabled = !uiState.isSaving && !uiState.isLoading && uiState.members.isNotEmpty(),
        onBottomClick = { onIntent(AddExpenseIntent.SaveClicked) },
        topBack = { onIntent(AddExpenseIntent.BackClicked) },
    ) {
        when {
            uiState.isLoading -> LoadingBlock()
            uiState.members.isEmpty() -> {
                EmptyState(AppIcon.WifiOff, tr("مش قادر أحمّل الأعضاء", "Can't load the members"), uiState.errorMessage ?: tr("حصل خطأ", "Something went wrong"))
                SoftButton(tr("جرّب تاني", "Try again"), { onIntent(AddExpenseIntent.RetryClicked) }, Modifier.fillMaxWidth())
            }
            else -> {
                val cents = uiState.amountText.toCentsOrZero()
                val chosen = uiState.members.map { it.id }.filter { it in uiState.participantIds }
                val shares = uiState.itemSplits ?: if (cents > 0 && chosen.isNotEmpty()) SplitEquallyUseCase()(cents, chosen) else emptyMap()

                // Scan the receipt (canvas: lime tile card).
                com.billsplitter.app.core.ui.SplitCard(modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.ScanClicked) }, padding = 14.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        com.billsplitter.app.core.ui.IconTile(AppIcon.Camera, AppColors.Action, AppColors.OnAction)
                        Column(Modifier.weight(1f)) {
                            Text(tr("صوّر فاتورة", "Scan a receipt"), style = MaterialTheme.typography.titleMedium)
                            Text(tr("نطلّع المبلغ والأصناف تلقائي", "We fill in the amount and items for you"), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                LabeledField(tr("المبلغ", "Amount")) {
                    AppField(uiState.amountText, { onIntent(AddExpenseIntent.AmountChanged(it)) }, "0.00", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                LabeledField(tr("الوصف", "Description")) { AppField(uiState.title, { onIntent(AddExpenseIntent.TitleChanged(it)) }, tr("عشا السمك", "Fish dinner"), Modifier.fillMaxWidth()) }
                Segmented(
                    listOf(tr("بالتساوي", "Equally"), tr("بالأصناف", "By items")),
                    selected = if (uiState.itemSplits != null) 1 else 0,
                ) { i -> if (i == 1) onIntent(AddExpenseIntent.ItemSplitClicked) else onIntent(AddExpenseIntent.SelectAllClicked) }

                // Who paid (canvas: forest card, single / several payers).
                Column(
                    Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(AppColors.Hero).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(tr("مين دفع؟", "Who paid?"), style = MaterialTheme.typography.titleMedium.copy(color = AppColors.OnHero), modifier = Modifier.weight(1f))
                        Segmented(listOf(tr("شخص واحد", "One person"), tr("أكتر من شخص", "Several")), selected = if (uiState.multiPayer) 1 else 0, dark = true) { i ->
                            if ((i == 1) != uiState.multiPayer) onIntent(AddExpenseIntent.MultiPayerToggled)
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).background(AppColors.Card).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.members.forEach { m ->
                            val idx = m.id.hashCode().let { if (it < 0) -it else it }
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                com.billsplitter.app.core.ui.Avatar(m.name.take(1).ifBlank { "👤" }, idx, 34)
                                Text(m.name + if (m.isMe) tr(" (أنت)", " (you)") else "", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1)
                                if (uiState.multiPayer) {
                                    AppField(uiState.payerAmounts[m.id].orEmpty(), { onIntent(AddExpenseIntent.PayerAmountChanged(m.id, it)) }, "0", Modifier.width(104.dp), keyboardType = KeyboardType.Decimal, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                                } else {
                                    val on = m.id == uiState.paidById
                                    Box(
                                        Modifier.size(26.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (on) AppColors.Action else AppColors.Bg3).clickableNoRipple { onIntent(AddExpenseIntent.PayerSelected(m.id)) },
                                        contentAlignment = androidx.compose.ui.Alignment.Center,
                                    ) { if (on) com.billsplitter.app.core.ui.AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.OnAction) }
                                }
                            }
                        }
                    }
                    if (uiState.multiPayer) {
                        val paidSum = uiState.payerAmounts.values.sumOf { it.toCentsOrZero() }
                        val diff = cents - paidSum
                        val frac = if (cents <= 0) 0f else (paidSum.toFloat() / cents).coerceIn(0f, 1f)
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f).height(6.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(3.dp)).background(AppColors.OnHero.copy(alpha = 0.15f))) {
                                Box(Modifier.fillMaxWidth(frac).height(6.dp).background(if (diff == 0L && cents > 0) AppColors.Action else androidx.compose.ui.graphics.Color(0xFFFFB59F)))
                            }
                            Text(
                                when {
                                    cents <= 0 -> tr("اكتب المبلغ الأول", "Enter the amount first")
                                    diff == 0L -> "${paidSum.formatCents()} / ${cents.formatCents()} ✓"
                                    diff > 0 -> tr("ناقص ${diff.formatCents()}", "${diff.formatCents()} short")
                                    else -> tr("زيادة ${(-diff).formatCents()}", "${(-diff).formatCents()} over")
                                },
                                style = MaterialTheme.typography.bodySmall.copy(color = if (diff == 0L && cents > 0) AppColors.Action else androidx.compose.ui.graphics.Color(0xFFFFB59F), fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                            )
                        }
                    }
                }

                // Split between: chips with each person's share.
                com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(tr("اتقسم بين", "Split between"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text(tr("تحديد الكل", "Select all"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Gold, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.SelectAllClicked) })
                    }
                    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.members.forEach { m ->
                            val on = m.id in uiState.participantIds
                            com.billsplitter.app.core.ui.StatusChip(
                                m.name + " · " + (shares[m.id] ?: 0L).formatCents(),
                                if (on) com.billsplitter.app.core.ui.ChipKind.Lime else com.billsplitter.app.core.ui.ChipKind.Neutral,
                                Modifier.clickableNoRipple { onIntent(AddExpenseIntent.ParticipantToggled(m.id)) },
                            )
                        }
                    }
                    Text(
                        when {
                            uiState.itemSplits != null -> tr("اتقسم بالأصناف: كل واحد عليه نصيبه من الأصناف (مع الخدمة والضريبة). دوس «تحديد الكل» علشان ترجع للتساوي.", "Split by items: each person owes their items (with service and VAT). Tap «Select all» to go back to equal.")
                            cents <= 0 || chosen.isEmpty() -> tr("اكتب المبلغ واختار الأشخاص، وهنقسّمه بالتساوي.", "Enter the amount and pick the people, and we'll split it equally.")
                            else -> { val low = shares.values.min(); val high = shares.values.max(); if (low == high) tr("كل واحد عليه ${low.formatCents()}", "Each owes ${low.formatCents()}") else tr("كل واحد عليه ${low.formatCents()} – ${high.formatCents()} (الفرق قروش التقريب)", "Each owes ${low.formatCents()} – ${high.formatCents()} (rounding)") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (uiState.formError != null) com.billsplitter.app.core.ui.InfoStrip(uiState.formError, com.billsplitter.app.core.ui.StripKind.Error)
            }
        }
    }
}

/** Canvas segmented control (grey track, white selected pill); [dark] = on the forest card. */
@Composable
private fun Segmented(options: List<String>, selected: Int, dark: Boolean = false, onSelect: (Int) -> Unit) {
    Row(
        Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp)).background(if (dark) AppColors.OnHero.copy(alpha = 0.1f) else AppColors.Bg3).padding(3.dp),
    ) {
        options.forEachIndexed { i, o ->
            val on = i == selected
            Text(
                o,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = when { on && dark -> AppColors.OnAction; on -> AppColors.Text; dark -> AppColors.OnHero.copy(alpha = 0.7f); else -> AppColors.Text2 },
                    fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal,
                ),
                modifier = Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                    .background(if (on) (if (dark) AppColors.Action else AppColors.Card) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickableNoRipple { onSelect(i) }.padding(horizontal = 12.dp, vertical = 7.dp),
            )
        }
    }
}

/** Figma PersonPill row: up to 3 share the width equally; more scroll sideways at a fixed width. */
@Composable
private fun MemberPills(members: List<Member>, selected: (Member) -> Boolean, amount: (Member) -> String, onClick: (Member) -> Unit) {
    val scroll = members.size > 3
    Row(
        Modifier.fillMaxWidth().then(if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        members.forEach { m ->
            PersonPill(
                avatar = m.name.take(1).ifBlank { "👤" }, colorIndex = m.id.hashCode().let { if (it < 0) -it else it },
                name = m.name + if (m.isMe) tr(" (أنت)", " (you)") else "", amount = amount(m), selected = selected(m), onClick = { onClick(m) },
                modifier = if (scroll) Modifier.width(112.dp) else Modifier.weight(1f),
            )
        }
    }
}

@Preview
@Composable
private fun AddExpensePreview() {
    val members = listOf(
        Member("a", "Andrew", isGhost = false, isMe = true, isOwner = true, balanceCents = 0),
        Member("b", "Mina", isGhost = true, isMe = false, isOwner = false, balanceCents = 0),
    )
    AppTheme {
        AddExpenseContent(
            AddExpenseUiState(groupName = tr("رحلة الساحل", "Beach trip"), members = members, title = tr("عشا", "Dinner"), amountText = "100", paidById = "a", participantIds = setOf("a", "b")),
            remember { SnackbarHostState() },
        ) {}
    }
}
