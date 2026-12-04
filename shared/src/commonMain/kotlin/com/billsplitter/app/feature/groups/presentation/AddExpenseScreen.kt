package com.billsplitter.app.feature.groups.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.PersonChip
import com.billsplitter.app.core.ui.SecTitle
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
    viewModel: AddExpenseViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.onIntent(AddExpenseIntent.Started) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) { AddExpenseUiEffect.Navigation.NavigateBack -> onNavigateBack() }
    }

    AddExpenseContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun AddExpenseContent(uiState: AddExpenseUiState, snackbar: SnackbarHostState, onIntent: (AddExpenseIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar,
        onBack = { onIntent(AddExpenseIntent.BackClicked) },
        bottomLabel = if (uiState.isSaving) "جاري الحفظ..." else "حفظ المصروف",
        bottomEnabled = !uiState.isSaving && !uiState.isLoading && uiState.members.isNotEmpty(),
        onBottomClick = { onIntent(AddExpenseIntent.SaveClicked) },
    ) {
        SecTitle("➕ مصروف جديد${if (uiState.groupName.isNotBlank()) " — ${uiState.groupName}" else ""}")
        when {
            uiState.isLoading -> LoadingBlock()
            uiState.members.isEmpty() -> EmptyState(
                "📡", "مش قادر أحمّل الأعضاء", uiState.errorMessage ?: "حصل خطأ", action = "↩ جرّب تاني" to { onIntent(AddExpenseIntent.RetryClicked) },
            )
            else -> {
                AppField(uiState.title, { onIntent(AddExpenseIntent.TitleChanged(it)) }, "على إيه؟ (مثلاً: عشا)", Modifier.fillMaxWidth())
                AppField(uiState.amountText, { onIntent(AddExpenseIntent.AmountChanged(it)) }, "المبلغ", Modifier.fillMaxWidth(), keyboardType = KeyboardType.Decimal)

                SecTitle("💳 مين دفع؟")
                MemberChips(uiState.members, selected = { it.id == uiState.paidById }) { onIntent(AddExpenseIntent.PayerSelected(it.id)) }

                SecTitle("👥 اتقسّم على مين؟")
                MemberChips(uiState.members, selected = { it.id in uiState.participantIds }) { onIntent(AddExpenseIntent.ParticipantToggled(it.id)) }
                Text(
                    "تحديد الكل",
                    style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold),
                    modifier = Modifier.clickableNoRipple { onIntent(AddExpenseIntent.SelectAllClicked) },
                )

                SharePreview(uiState)
                if (uiState.formError != null) InlineError(uiState.formError)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberChips(members: List<Member>, selected: (Member) -> Boolean, onClick: (Member) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        members.forEach { m ->
            PersonChip(
                emoji = m.name.take(1).ifBlank { "👤" },
                name = m.name + if (m.isMe) " (أنت)" else "",
                colorIndex = m.id.hashCode().let { if (it < 0) -it else it },
                selected = selected(m),
                onClick = { onClick(m) },
            )
        }
    }
}

/** Live "each pays" line so the split is visible before saving. */
@Composable
private fun SharePreview(uiState: AddExpenseUiState) {
    val cents = uiState.amountText.toCentsOrZero()
    val chosen = uiState.members.map { it.id }.filter { it in uiState.participantIds }
    if (cents <= 0 || chosen.isEmpty()) {
        Hint("اكتب المبلغ واختار الأشخاص — هنقسّمه بالتساوي.")
        return
    }
    val shares = SplitEquallyUseCase()(cents, chosen)
    val low = shares.values.min()
    val high = shares.values.max()
    AppCard {
        Text(
            if (low == high) "كل واحد عليه ${low.formatCents()}" else "كل واحد عليه ${low.formatCents()} – ${high.formatCents()} (الفرق قروش التقريب)",
            style = MaterialTheme.typography.titleMedium,
        )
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
