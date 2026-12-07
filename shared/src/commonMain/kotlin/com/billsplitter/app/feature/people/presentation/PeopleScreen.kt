package com.billsplitter.app.feature.people.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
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
import com.billsplitter.app.core.ui.PersonChip
import androidx.compose.ui.draw.blur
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
    onNavigateToPro: () -> Unit,
    viewModel: PeopleViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            PeopleUiEffect.Navigation.NavigateBack -> onNavigateBack()
            PeopleUiEffect.Navigation.ToAssign -> onNavigateToAssign()
            PeopleUiEffect.Navigation.ToPro -> onNavigateToPro()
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
        SavedPeopleSection(uiState, onIntent)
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
/** Figma P1 (Pro: tap a saved name to add it) and P2 (lapsed: blurred names + renew). */
@Composable
private fun SavedPeopleSection(uiState: PeopleUiState, onIntent: (PeopleIntent) -> Unit) {
    val usable = uiState.saved.filter { !it.locked && it.name != null }
    when {
        uiState.isPro && usable.isNotEmpty() -> {
            Text(tr("أسماء محفوظة", "Saved names"), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val onBill = uiState.people.map { it.name.lowercase() }.toSet()
                usable.forEachIndexed { i, s ->
                    PersonChip(
                        emoji = "👤", name = s.name.orEmpty(), colorIndex = i,
                        selected = s.name.orEmpty().lowercase() in onBill,
                        onClick = { onIntent(PeopleIntent.SavedClicked(s.id)) },
                    )
                }
            }
        }
        !uiState.isPro && uiState.lockedCount > 0 -> {
            Text(tr("أسماء محفوظة 🔒", "Saved names 🔒"), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(minOf(uiState.lockedCount, 8)) { i ->
                    Text(
                        "••••••", modifier = Modifier.blur(6.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Hint(tr("عندك ${uiState.lockedCount} اسم محفوظ. جدّد Pro وهترجعلك كلهم.", "You have ${uiState.lockedCount} saved names. Renew Pro and they all come back."))
            GoldButton(tr("جدّد Pro وارجّع أسماءك", "Renew Pro and get your names back"), { onIntent(PeopleIntent.UnlockClicked) }, Modifier.fillMaxWidth())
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
