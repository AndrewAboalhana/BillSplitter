package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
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
        subtitle = tr("اكتب التفاصيل واختار مين دفع", "Enter the details and pick who paid"),
        bottomLabel = if (uiState.isSaving) tr("جاري الحفظ...", "Saving...") else tr("حفظ المصروف", "Save expense"),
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
                SoftButton(tr("صوّر الفاتورة وحدّد المبلغ تلقائي", "Snap the receipt and set the amount automatically"), { onIntent(AddExpenseIntent.ScanClicked) }, Modifier.fillMaxWidth())
                SoftButton(tr("🧾 قسّم بالأصناف (كل صنف على ناس معينة)", "🧾 Split by items (each item on specific people)"), { onIntent(AddExpenseIntent.ItemSplitClicked) }, Modifier.fillMaxWidth())
                LabeledField(tr("الوصف", "Description")) { AppField(uiState.title, { onIntent(AddExpenseIntent.TitleChanged(it)) }, tr("عشا الأربع", "Dinner for four"), Modifier.fillMaxWidth()) }
                LabeledField(tr("المبلغ", "Amount")) {
                    AppField(uiState.amountText, { onIntent(AddExpenseIntent.AmountChanged(it)) }, "0.00", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)
                }
                val cents = uiState.amountText.toCentsOrZero()
                val chosen = uiState.members.map { it.id }.filter { it in uiState.participantIds }
                val shares = uiState.itemSplits ?: if (cents > 0 && chosen.isNotEmpty()) SplitEquallyUseCase()(cents, chosen) else emptyMap()

                SectionLabel(tr("مين دفع؟", "Who paid?"))
                if (!uiState.multiPayer) {
                    MemberPills(uiState.members, selected = { it.id == uiState.paidById }, amount = { if (it.id == uiState.paidById) cents.formatCents() else "0.00" }) {
                        onIntent(AddExpenseIntent.PayerSelected(it.id))
                    }
                } else {
                    uiState.members.forEach { m ->
                        LabeledField(m.name + if (m.isMe) tr(" (أنت)", " (you)") else "") {
                            AppField(uiState.payerAmounts[m.id].orEmpty(), { onIntent(AddExpenseIntent.PayerAmountChanged(m.id, it)) }, "0.00", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)
                        }
                    }
                    val paidSum = uiState.payerAmounts.values.sumOf { it.toCentsOrZero() }
                    val diff = cents - paidSum
                    Banner(
                        if (cents > 0 && diff == 0L) BannerKind.Info else BannerKind.Error,
                        when {
                            cents <= 0 -> tr("اكتب المبلغ الأول وبعدين وزّع مين دفع كام.", "Enter the amount first, then split who paid how much.")
                            diff == 0L -> tr("تمام — مجموع اللي اتدفع = ${cents.formatCents()}", "All good — total paid = ${cents.formatCents()}")
                            diff > 0 -> tr("لسه ناقص ${diff.formatCents()} علشان يساوي المبلغ", "Still ${diff.formatCents()} short of the amount")
                            else -> tr("زيادة ${(-diff).formatCents()} عن المبلغ", "${(-diff).formatCents()} over the amount")
                        },
                    )
                }
                Text(
                    if (uiState.multiPayer) tr("↩ دافع واحد بس", "↩ Single payer only") else tr("👥 أكتر من واحد دفع (بمبالغ مختلفة)", "👥 More than one payer (different amounts)"),
                    style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold),
                    modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.MultiPayerToggled) },
                )
                SectionLabel(tr("اتقسم على", "Split between"))
                MemberPills(uiState.members, selected = { it.id in uiState.participantIds }, amount = { (shares[it.id] ?: 0L).formatCents() }) {
                    onIntent(AddExpenseIntent.ParticipantToggled(it.id))
                }
                Text(
                    tr("تحديد الكل", "Select all"),
                    style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold),
                    modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.SelectAllClicked) },
                )
                if (uiState.itemSplits != null) {
                    Banner(BannerKind.Info, tr("اتقسم بالأصناف: كل واحد عليه نصيبه من الأصناف اللي اتحسبت عليه (مع الخدمة والضريبة). دوس \"تحديد الكل\" علشان ترجع للقسمة بالتساوي.", "Split by items: each person owes their share of the items assigned to them (with service and VAT). Tap \"Select all\" to go back to an equal split."))
                } else if (cents <= 0 || chosen.isEmpty()) {
                    Banner(BannerKind.Info, tr("اكتب المبلغ واختار الأشخاص، وهنقسّمه بالتساوي.", "Enter the amount and pick the people, and we'll split it equally."))
                } else {
                    val low = shares.values.min()
                    val high = shares.values.max()
                    Banner(BannerKind.Info, if (low == high) tr("كل واحد عليه ${low.formatCents()}", "Each owes ${low.formatCents()}") else tr("كل واحد عليه ${low.formatCents()} – ${high.formatCents()} (الفرق قروش التقريب)", "Each owes ${low.formatCents()} – ${high.formatCents()} (the difference is rounding)"))
                }
                if (uiState.formError != null) Banner(BannerKind.Error, uiState.formError)
            }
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
