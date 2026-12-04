package com.billsplitter.app.feature.people.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AddButton
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Avatar
import com.billsplitter.app.core.ui.DelButton
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.ListCard
import com.billsplitter.app.core.ui.SecTitle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.feature.bill.domain.model.Person
import kotlinx.coroutines.launch
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PeopleScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAssign: () -> Unit,
    viewModel: PeopleViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            PeopleUiEffect.Navigation.NavigateBack -> onNavigateBack()
            PeopleUiEffect.Navigation.ToAssign -> onNavigateToAssign()
            is PeopleUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
        }
    }

    PeopleContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun PeopleContent(uiState: PeopleUiState, snackbar: SnackbarHostState, onIntent: (PeopleIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar,
        step = 1,
        onBack = { onIntent(PeopleIntent.BackClicked) },
        bottomLabel = "التالي →",
        onBottomClick = { onIntent(PeopleIntent.NextClicked) },
    ) {
        SecTitle("👥 من في الجماعة؟")
        if (uiState.people.isEmpty()) {
            AppCard {
                Text("👋", fontSize = 42.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                Text("ابدأ بإضافة أشخاص", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
                Text("اكتب الاسم في الأسفل", style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
        uiState.people.forEach { p ->
            ListCard {
                Avatar(p.emoji, p.colorIndex)
                Text(p.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), modifier = Modifier.weight(1f))
                DelButton { onIntent(PeopleIntent.RemoveClicked(p.id)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppField(uiState.nameInput, { onIntent(PeopleIntent.NameChanged(it)) }, "اسم الشخص...", Modifier.weight(1f))
            AddButton { onIntent(PeopleIntent.AddClicked) }
        }
        Hint("💡 أضف اسمك وأسماء أصحابك\nبعد كده هتختار كل واحد اللي اخده")
    }
}

@Preview
@Composable
private fun PeoplePreview() {
    AppTheme {
        PeopleContent(
            PeopleUiState(people = listOf(Person("p1", "أحمد", "😊", 0), Person("p2", "سارة", "😎", 1), Person("p3", "كريم", "🤩", 2))),
            remember { SnackbarHostState() },
        ) {}
    }
}

@Preview
@Composable
private fun PeopleEmptyPreview() { AppTheme { PeopleContent(PeopleUiState(), remember { SnackbarHostState() }) {} } }
