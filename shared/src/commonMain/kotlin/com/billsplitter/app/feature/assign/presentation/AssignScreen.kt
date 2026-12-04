package com.billsplitter.app.feature.assign.presentation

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
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AssignScreen(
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

    AssignContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun AssignContent(uiState: AssignUiState, snackbar: SnackbarHostState, onIntent: (AssignIntent) -> Unit) {
    val bill = uiState.bill
    StepScaffold(
        snackbar = snackbar,
        step = 2,
        onBack = { onIntent(AssignIntent.BackClicked) },
        bottomLabel = "التالي →",
        onBottomClick = { onIntent(AssignIntent.NextClicked) },
    ) {
        Progress(bill)
        GhostButton("👥 قسّم الكل على الكل", { onIntent(AssignIntent.SplitAllClicked) }, Modifier.fillMaxWidth())
        bill.items.forEach { item -> AssignCard(item, bill, onIntent) }
    }
}

/** Figma "ProgressRow" (web .prog-wrap). */
@Composable
private fun Progress(bill: Bill) {
    val total = bill.items.size
    val done = bill.assignedCount
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$done/$total تم التعيين", style = MaterialTheme.typography.labelMedium)
        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(4.dp)).background(AppColors.Bg3)) {
            Box(
                Modifier.fillMaxWidth(if (total == 0) 0f else done.toFloat() / total).fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(AppColors.Gold, AppColors.Green)))
            )
        }
    }
}

/** Figma "AssignCard" (web .assign-card): green when at least one person is assigned. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssignCard(item: BillItem, bill: Bill, onIntent: (AssignIntent) -> Unit) {
    val assigned = bill.assignments[item.id].orEmpty()
    val ok = assigned.isNotEmpty()
    val shape = RoundedCornerShape(15.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (ok) AppColors.Green.copy(alpha = 0.025f) else AppColors.Card)
            .border(BorderStroke(1.5.dp, if (ok) AppColors.Green.copy(alpha = 0.28f) else AppColors.Border), shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.name, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text))
                if (!ok) Text("⚠️ لم يُعيَّن", style = MaterialTheme.typography.labelSmall.copy(color = AppColors.Red))
                if (assigned.size > 1) {
                    Text("÷${assigned.size} أشخاص • ${(item.price / assigned.size).format2()} / شخص", style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(item.price.format2(), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            bill.people.forEach { p ->
                PersonChip(p.emoji, p.name, p.colorIndex, selected = p.id in assigned) { onIntent(AssignIntent.PersonToggled(item.id, p.id)) }
            }
        }
    }
}

private val previewBill = Bill(
    items = listOf(BillItem("i0", "برجر كلاسيك", 185.0), BillItem("i1", "بيتزا مارجريتا", 160.0), BillItem("i2", "عصير برتقال", 45.0)),
    people = listOf(Person("p0", "أحمد", "😊", 0), Person("p1", "سارة", "😎", 1), Person("p2", "كريم", "🤩", 2)),
    assignments = mapOf("i0" to setOf("p0", "p1"), "i1" to setOf("p2")),
    currency = "ج.م",
)

@Preview
@Composable
private fun AssignPreview() {
    AppTheme { AssignContent(AssignUiState(bill = previewBill), remember { SnackbarHostState() }) {} }
}
