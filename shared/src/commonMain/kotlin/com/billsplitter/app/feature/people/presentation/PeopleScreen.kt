package com.billsplitter.app.feature.people.presentation

import com.billsplitter.app.core.i18n.tr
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
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.PersonRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
        title = tr("الأشخاص", "People"),
        onBack = { onIntent(PeopleIntent.BackClicked) },
        bottomLabel = tr("التالي", "Next"),
        onBottomClick = { onIntent(PeopleIntent.NextClicked) },
    ) {
        LabeledField(tr("اسم الشخص", "Person's name")) {
            AppField(uiState.nameInput, { onIntent(PeopleIntent.NameChanged(it)) }, tr("اكتب هنا", "Type here"), Modifier.fillMaxWidth())
        }
        GoldButton(tr("إضافة", "Add"), { onIntent(PeopleIntent.AddClicked) }, Modifier.fillMaxWidth())
        if (uiState.people.isEmpty()) {
            EmptyState(AppIcon.Users, tr("مفيش أشخاص لسه", "No people yet"), tr("ضيف اسمك وأسماء صحابك.", "Add your name and your friends' names."))
        } else {
            Text(tr("صحابك في الفاتورة", "Your friends on the bill"), style = MaterialTheme.typography.titleMedium)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                uiState.people.forEach { p ->
                    PersonRow(
                        avatar = p.emoji, colorIndex = p.colorIndex, name = p.name, caption = "", trailing = null,
                        trailingContent = { DelButton { onIntent(PeopleIntent.RemoveClicked(p.id)) } },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PeoplePreview() {
    AppTheme {
        PeopleContent(
            PeopleUiState(people = listOf(Person("p1", tr("أحمد", "Ahmed"), "😊", 0), Person("p2", tr("سارة", "Sara"), "😎", 1), Person("p3", tr("كريم", "Karim"), "🤩", 2))),
            remember { SnackbarHostState() },
        ) {}
    }
}

@Preview
@Composable
private fun PeopleEmptyPreview() { AppTheme { PeopleContent(PeopleUiState(), remember { SnackbarHostState() }) {} } }
