package com.billsplitter.app.feature.groups.presentation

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
        title = "مصروف جديد",
        subtitle = "اكتب التفاصيل واختار مين دفع",
        bottomLabel = if (uiState.isSaving) "جاري الحفظ..." else "حفظ المصروف",
        bottomEnabled = !uiState.isSaving && !uiState.isLoading && uiState.members.isNotEmpty(),
        onBottomClick = { onIntent(AddExpenseIntent.SaveClicked) },
        topBack = { onIntent(AddExpenseIntent.BackClicked) },
    ) {
        when {
            uiState.isLoading -> LoadingBlock()
            uiState.members.isEmpty() -> {
                EmptyState(AppIcon.WifiOff, "مش قادر أحمّل الأعضاء", uiState.errorMessage ?: "حصل خطأ")
                SoftButton("جرّب تاني", { onIntent(AddExpenseIntent.RetryClicked) }, Modifier.fillMaxWidth())
            }
            else -> {
                SoftButton("صوّر الفاتورة وحدّد المبلغ تلقائي", { onIntent(AddExpenseIntent.ScanClicked) }, Modifier.fillMaxWidth())
                SoftButton("🧾 قسّم بالأصناف (كل صنف على ناس معينة)", { onIntent(AddExpenseIntent.ItemSplitClicked) }, Modifier.fillMaxWidth())
                LabeledField("الوصف") { AppField(uiState.title, { onIntent(AddExpenseIntent.TitleChanged(it)) }, "عشا الأربع", Modifier.fillMaxWidth()) }
                LabeledField("المبلغ") {
                    AppField(uiState.amountText, { onIntent(AddExpenseIntent.AmountChanged(it)) }, "0.00", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)
                }
                val cents = uiState.amountText.toCentsOrZero()
                val chosen = uiState.members.map { it.id }.filter { it in uiState.participantIds }
                val shares = uiState.itemSplits ?: if (cents > 0 && chosen.isNotEmpty()) SplitEquallyUseCase()(cents, chosen) else emptyMap()

                SectionLabel("مين دفع؟")
                if (!uiState.multiPayer) {
                    MemberPills(uiState.members, selected = { it.id == uiState.paidById }, amount = { if (it.id == uiState.paidById) cents.formatCents() else "0.00" }) {
                        onIntent(AddExpenseIntent.PayerSelected(it.id))
                    }
                } else {
                    uiState.members.forEach { m ->
                        LabeledField(m.name + if (m.isMe) " (أنت)" else "") {
                            AppField(uiState.payerAmounts[m.id].orEmpty(), { onIntent(AddExpenseIntent.PayerAmountChanged(m.id, it)) }, "0.00", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)
                        }
                    }
                    val paidSum = uiState.payerAmounts.values.sumOf { it.toCentsOrZero() }
                    val diff = cents - paidSum
                    Banner(
                        if (cents > 0 && diff == 0L) BannerKind.Info else BannerKind.Error,
                        when {
                            cents <= 0 -> "اكتب المبلغ الأول وبعدين وزّع مين دفع كام."
                            diff == 0L -> "تمام — مجموع اللي اتدفع = ${cents.formatCents()}"
                            diff > 0 -> "لسه ناقص ${diff.formatCents()} علشان يساوي المبلغ"
                            else -> "زيادة ${(-diff).formatCents()} عن المبلغ"
                        },
                    )
                }
                Text(
                    if (uiState.multiPayer) "↩ دافع واحد بس" else "👥 أكتر من واحد دفع (بمبالغ مختلفة)",
                    style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold),
                    modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.MultiPayerToggled) },
                )
                SectionLabel("اتقسم على")
                MemberPills(uiState.members, selected = { it.id in uiState.participantIds }, amount = { (shares[it.id] ?: 0L).formatCents() }) {
                    onIntent(AddExpenseIntent.ParticipantToggled(it.id))
                }
                Text(
                    "تحديد الكل",
                    style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold),
                    modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.SelectAllClicked) },
                )
                if (uiState.itemSplits != null) {
                    Banner(BannerKind.Info, "اتقسم بالأصناف: كل واحد عليه نصيبه من الأصناف اللي اتحسبت عليه (مع الخدمة والضريبة). دوس \"تحديد الكل\" علشان ترجع للقسمة بالتساوي.")
                } else if (cents <= 0 || chosen.isEmpty()) {
                    Banner(BannerKind.Info, "اكتب المبلغ واختار الأشخاص، وهنقسّمه بالتساوي.")
                } else {
                    val low = shares.values.min()
                    val high = shares.values.max()
                    Banner(BannerKind.Info, if (low == high) "كل واحد عليه ${low.formatCents()}" else "كل واحد عليه ${low.formatCents()} – ${high.formatCents()} (الفرق قروش التقريب)")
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
                name = m.name + if (m.isMe) " (أنت)" else "", amount = amount(m), selected = selected(m), onClick = { onClick(m) },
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
            AddExpenseUiState(groupName = "رحلة الساحل", members = members, title = "عشا", amountText = "100", paidById = "a", participantIds = setOf("a", "b")),
            remember { SnackbarHostState() },
        ) {}
    }
}
