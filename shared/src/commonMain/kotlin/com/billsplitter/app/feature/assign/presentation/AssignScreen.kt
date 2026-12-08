/**
 * AssignScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
﻿package com.billsplitter.app.feature.assign.presentation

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
    val cur = currencyLabel(bill.currency)
    // Each person's running share of the raw item prices (items split evenly between everyone assigned to them).
    val owed = bill.people.associate { p ->
        p.id to bill.items.sumOf { item ->
            val who = bill.assignments[item.id].orEmpty()
            if (p.id in who) item.price / who.size else 0.0
        }
    }
    StepScaffold(
        snackbar = snackbar,
        title = tr("مين أكل إيه؟", "Who ate what?"),
        subtitle = tr("اختار الشخص واضغط على الأصناف بتاعته.", "Pick a person and tap their items."),
        onBack = { onIntent(AssignIntent.BackClicked) },
        bottomLabel = tr("التالي", "Next"),
        onBottomClick = { onIntent(AssignIntent.NextClicked) },
    ) {
        val total = bill.items.size
        val done = bill.assignedCount
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            bill.people.forEach { p ->
                PersonPill(
                    avatar = p.emoji, colorIndex = p.colorIndex, name = p.name,
                    amount = (owed[p.id] ?: 0.0).format2(),
                    selected = p.id == uiState.activePersonId,
                    onClick = { onIntent(AssignIntent.PersonSelected(p.id)) },
                    modifier = Modifier.width(76.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            bill.items.forEach { item ->
                val who = bill.assignments[item.id].orEmpty()
                val names = bill.people.filter { it.id in who }.joinToString(tr("، ", ", ")) { it.name }
                ItemRowCard(
                    name = item.name,
                    caption = if (who.isEmpty()) tr("لسه مش متوزّع", "Not assigned yet") else names,
                    price = item.price.format2(),
                    assigned = uiState.activePersonId in who,
                    onClick = { onIntent(AssignIntent.ItemClicked(item.id)) },
                )
            }
        }
        StepProgress(tr("اتوزّع $done من $total", "Assigned $done of $total"), if (total == 0) 0f else done.toFloat() / total)
        com.billsplitter.app.core.ui.PillButton(tr("قسّم الكل على الكل", "Split everything between everyone"), { onIntent(AssignIntent.SplitAllClicked) }, Modifier.fillMaxWidth(), style = com.billsplitter.app.core.ui.PillStyle.Ghost)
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
