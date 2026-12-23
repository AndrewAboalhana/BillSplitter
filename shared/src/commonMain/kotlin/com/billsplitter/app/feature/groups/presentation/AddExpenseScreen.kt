/**
 * AddExpenseScreen — "مصروف جديد" in a group (canvas "Split — New Identity" › Add expense).
 *
 * - Top bar: back circle, title, lime camera circle (scan the receipt → amount, or items with "بالأصناف").
 * - Big centred amount: "المبلغ", 44sp editable number + "ج.م".
 * - "الوصف" field.
 * - Segmented "بالتساوي / بالأصناف" (by items opens the scanner + item assignment for the group members).
 * - "مين دفع؟" white card: lime "أكتر من شخص" chip toggles several payers. Single payer = lime check circle per
 *   row; several = 110dp amount field per row and a mint "تمام — المدفوع = X" strip (yellow when short/over).
 * - By items: the amount is locked to the items' total and "كل واحد عليه" lists each member's items, with "عدّل التوزيع"
 *   to reopen them. Switching to "بالتساوي" and back keeps the split; a new scan asks first.
 * - Equally: "اتقسم بين" lime chips "name · share" (tap to include/exclude), "تحديد الكل", and an explanation line.
 * - Bottom: lime "احفظ المصروف". Money is integer cents; equal shares via SplitEquallyUseCase.
 *
 * Created by Andrew Abo Alhana — AA
 */
@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.billsplitter.app.feature.groups.presentation

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.sp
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
    onNavigateToAssign: () -> Unit,
    viewModel: AddExpenseViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.onIntent(AddExpenseIntent.Started) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            AddExpenseUiEffect.Navigation.NavigateBack -> onNavigateBack()
            AddExpenseUiEffect.Navigation.ToScan -> onNavigateToScan()
            AddExpenseUiEffect.Navigation.ToAssign -> onNavigateToAssign()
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
    uiState.duplicateOf?.let { title ->
        com.billsplitter.app.core.ui.ConfirmDialog(
            title = tr("اتضاف قبل كده؟", "Already added?"),
            message = tr("فيه مصروف بنفس المبلغ اتضاف في آخر 24 ساعة («$title»). تضيفه برضه؟", "An expense with the same amount was added in the last 24 hours (“$title”). Add it anyway?"),
            confirmLabel = tr("أيوه، ضيفه", "Yes, add it"),
            onConfirm = { onIntent(AddExpenseIntent.DuplicateConfirmed) },
            onDismiss = { onIntent(AddExpenseIntent.DuplicateDismissed) },
        )
    }
    if (uiState.confirmRescan) com.billsplitter.app.core.ui.ConfirmDialog(
        title = tr("تبدأ فاتورة جديدة؟", "Start a new receipt?"),
        message = tr("الأصناف وتوزيعهم هيتبدّلوا بالفاتورة الجديدة.", "The new receipt will replace your items and who is on them."),
        confirmLabel = tr("كمّل بتوزيعي", "Keep my split"),
        onConfirm = { onIntent(AddExpenseIntent.RescanDismissed) },
        onDismiss = { onIntent(AddExpenseIntent.RescanDismissed) },
        cancelLabel = tr("فاتورة جديدة", "New receipt"),
        onCancel = { onIntent(AddExpenseIntent.RescanConfirmed) },
    )
    StepScaffold(
        snackbar = snackbar,
        title = tr("مصروف جديد", "New expense"),
                bottomLabel = if (uiState.isSaving) tr("جاري الحفظ...", "Saving...") else tr("احفظ المصروف", "Save expense"),
        bottomEnabled = !uiState.isSaving && !uiState.isLoading && uiState.members.isNotEmpty(),
        onBottomClick = { onIntent(AddExpenseIntent.SaveClicked) },
        topBack = { onIntent(AddExpenseIntent.BackClicked) },
        // Canvas: lime scan circle at the end of the top bar.
        topAction = {
            Box(
                Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(AppColors.Action).clickableNoRipple { onIntent(AddExpenseIntent.ScanClicked) },
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) { com.billsplitter.app.core.ui.AppIconView(AppIcon.Camera, size = 20.dp, tint = AppColors.OnAction) }
        },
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
                val shares = if (cents > 0 && chosen.isNotEmpty()) SplitEquallyUseCase()(cents, chosen) else emptyMap()

                // Big centred amount ("المبلغ" + 44sp number + currency).
                Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (uiState.byItems) Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        com.billsplitter.app.core.ui.AppIconView(AppIcon.Lock, size = 13.dp, tint = AppColors.Text2)
                        Text(itemsTotalLabel(uiState.itemCount), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
                    } else Text(tr("المبلغ", "Amount"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
                    // Field width = measured text width (no inner scrolling); font shrinks for long amounts; digits stay LTR.
                    val amountSize = when { uiState.amountText.length > 10 -> 30.sp; uiState.amountText.length > 7 -> 36.sp; else -> 44.sp }
                    val amountStyle = MaterialTheme.typography.headlineLarge.copy(fontSize = amountSize, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = AppColors.Text, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
                    val density = androidx.compose.ui.platform.LocalDensity.current
                    val textWidth = with(density) { measurer.measure(uiState.amountText.ifEmpty { "0" }, amountStyle, maxLines = 1, softWrap = false).size.width.toDp() }
                    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    if (uiState.byItems) Row(Modifier.clickableNoRipple { onIntent(AddExpenseIntent.EditItemSplitClicked) }, verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                        Text(uiState.amountText, style = amountStyle, maxLines = 1)
                        Text(" " + tr("ج.م", "EGP"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = AppColors.Text2), modifier = Modifier.padding(bottom = 8.dp))
                    } else Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                        androidx.compose.foundation.text.BasicTextField(
                            value = uiState.amountText, onValueChange = { onIntent(AddExpenseIntent.AmountChanged(it)) }, singleLine = true,
                            textStyle = amountStyle,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(AppColors.Hero),
                            modifier = Modifier.width(androidx.compose.ui.unit.max(60.dp, textWidth + 12.dp)).then(Modifier.widthIn(max = 260.dp)),
                            decorationBox = { inner -> Box(contentAlignment = androidx.compose.ui.Alignment.Center) { if (uiState.amountText.isEmpty()) Text("0", style = amountStyle.copy(color = AppColors.Text2.copy(alpha = 0.5f))); inner() } },
                        )
                        Text(" " + tr("ج.م", "EGP"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = AppColors.Text2), modifier = Modifier.padding(bottom = 8.dp))
                    }
                    }
                }
                LabeledField(tr("الوصف", "Description")) { AppField(uiState.title, { onIntent(AddExpenseIntent.TitleChanged(it)) }, tr("عشا السمك", "Fish dinner"), Modifier.fillMaxWidth()) }
                Segmented(
                    listOf(tr("بالتساوي", "Equally"), tr("بالأصناف", "By items")),
                    selected = if (uiState.byItems) 1 else 0,
                ) { i -> if (i == 1) onIntent(AddExpenseIntent.ItemSplitClicked) else onIntent(AddExpenseIntent.EqualSplitClicked) }
                if (!uiState.byItems && uiState.hasItemSplit) com.billsplitter.app.core.ui.InfoStrip(
                    tr("توزيعك بالأصناف محفوظ. ارجع لـ «بالأصناف» وهتلاقيه زي ما سبته.", "Your split by items is saved. Go back to “By items” and it's as you left it."),
                    com.billsplitter.app.core.ui.StripKind.Success,
                )

                // Who paid (canvas: white card; lime "أكتر من شخص" chip toggles several payers).
                com.billsplitter.app.core.ui.SplitCard(gap = 4.dp) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(tr("مين دفع؟", "Who paid?"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        com.billsplitter.app.core.ui.StatusChip(
                            tr("أكتر من شخص", "Several people"),
                            if (uiState.multiPayer) com.billsplitter.app.core.ui.ChipKind.Lime else com.billsplitter.app.core.ui.ChipKind.Neutral,
                            Modifier.clickableNoRipple { onIntent(AddExpenseIntent.MultiPayerToggled) },
                        )
                    }
                    uiState.members.forEachIndexed { mi, m ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PayerAvatar(m.name, mi, m.avatarUrl)
                            Text(m.name + if (m.isMe) tr(" (انت)", " (you)") else "", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), modifier = Modifier.weight(1f), maxLines = 1)
                            if (uiState.multiPayer) {
                                AppField(uiState.payerAmounts[m.id].orEmpty(), { onIntent(AddExpenseIntent.PayerAmountChanged(m.id, it)) }, "0", Modifier.width(110.dp), keyboardType = KeyboardType.Decimal, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            } else {
                                val on = m.id == uiState.paidById
                                Box(
                                    Modifier.size(26.dp).clip(androidx.compose.foundation.shape.CircleShape).background(if (on) AppColors.Action else AppColors.Bg3).clickableNoRipple { onIntent(AddExpenseIntent.PayerSelected(m.id)) },
                                    contentAlignment = androidx.compose.ui.Alignment.Center,
                                ) { if (on) com.billsplitter.app.core.ui.AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.OnAction) }
                            }
                        }
                    }
                    if (uiState.multiPayer) {
                        val paidSum = uiState.payerAmounts.values.sumOf { it.toCentsOrZero() }
                        val diff = cents - paidSum
                        val ok = diff == 0L && cents > 0
                        com.billsplitter.app.core.ui.InfoStrip(
                            when {
                                cents <= 0 -> tr("اكتب المبلغ الأول", "Enter the amount first")
                                ok -> tr("تمام — المدفوع = ${cents.formatCents()}", "All good — paid = ${cents.formatCents()}")
                                diff > 0 -> tr("ناقص ${diff.formatCents()}", "${diff.formatCents()} short")
                                else -> tr("زيادة ${(-diff).formatCents()}", "${(-diff).formatCents()} over")
                            },
                            if (ok) com.billsplitter.app.core.ui.StripKind.Success else com.billsplitter.app.core.ui.StripKind.Warning,
                            icon = if (ok) AppIcon.Check else null,
                        )
                    }
                }

                // By items: read-only shares with what they are made of; equally: chips to include / exclude people.
                if (uiState.byItems) ItemSharesCard(uiState, onIntent) else com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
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

private fun itemsTotalLabel(n: Int): String = tr(
    when { n == 1 -> "صنف واحد"; n == 2 -> "مجموع صنفين"; n in 3..10 -> "مجموع $n أصناف"; else -> "مجموع $n صنف" },
    if (n == 1) "1 item" else "Total of $n items",
)

/**
 * "كل واحد عليه" while splitting by items (canvas › ExpenseByItems): photo, name, their items, amount. Nothing here is
 * tappable except "عدّل التوزيع", so a stray tap can't undo the split.
 */
@Composable
private fun ItemSharesCard(uiState: AddExpenseUiState, onIntent: (AddExpenseIntent) -> Unit) {
    com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
        Text(tr("كل واحد عليه", "Each owes"), style = MaterialTheme.typography.titleMedium)
        val splits = uiState.itemSplits
        if (splits == null) com.billsplitter.app.core.ui.InfoStrip(
            tr("فيه ${uiState.itemsLeft} من ${uiState.itemCount} أصناف لسه من غير حد", "${uiState.itemsLeft} of ${uiState.itemCount} items still have nobody"), com.billsplitter.app.core.ui.StripKind.Warning,
        ) else uiState.members.forEachIndexed { i, m ->
            val c = splits[m.id] ?: 0L
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PayerAvatar(m.name, i, m.avatarUrl)
                Column(Modifier.weight(1f)) {
                    Text(m.name + if (m.isMe) tr(" (انت)", " (you)") else "", style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp), maxLines = 1)
                    val names = uiState.itemNames[m.id].orEmpty()
                    Text(
                        if (names.isEmpty()) tr("مش مشارك", "Not included") else names.joinToString(tr("، ", ", ")),
                        style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Text(c.formatCents(), style = MaterialTheme.typography.titleMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, color = if (c > 0) AppColors.Text else AppColors.Text2))
            }
        }
        com.billsplitter.app.core.ui.PillButton(tr("عدّل التوزيع", "Edit the split"), { onIntent(AddExpenseIntent.EditItemSplitClicked) }, Modifier.fillMaxWidth(), style = com.billsplitter.app.core.ui.PillStyle.Ghost, icon = AppIcon.Pencil)
    }
}

/** 36dp initial avatar (lime, mint, peach, blue cycle) for the payer rows. */
@Composable
private fun PayerAvatar(name: String, index: Int, photoUrl: String? = null) {
    val (bg, fg) = when (index % 4) {
        0 -> AppColors.Action to AppColors.OnAction
        1 -> AppColors.Mint to AppColors.OnMint
        2 -> AppColors.Peach to AppColors.OnPeach
        else -> androidx.compose.ui.graphics.Color(0xFFE6ECF7) to androidx.compose.ui.graphics.Color(0xFF2B4C7E)
    }
    if (photoUrl != null) { com.billsplitter.app.feature.profile.presentation.AvatarImage(photoUrl, name, 36.dp, bg, fg); return }
    Box(Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(bg), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Text(name.trim().take(1).ifBlank { "؟" }, style = MaterialTheme.typography.titleSmall.copy(color = fg))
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
