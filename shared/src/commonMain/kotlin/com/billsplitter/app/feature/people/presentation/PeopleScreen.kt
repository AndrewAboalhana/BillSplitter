/**
 * PeopleScreen — "مين معاك؟" (canvas "Split — New Identity" › People).
 *
 * - Top bar: back circle + "مين معاك؟" (no bottom back button).
 * - Input row: "اسم الشخص" field (54dp, 16dp radius) + forest square add button with a lime plus.
 * - People card: one white card, a row per person — 42dp initial avatar cycling lime / mint / peach / blue tints,
 *   bold name, "ده أنا" chip (lime on the person who is you → History "فيها أنا"), muted ✕ to remove; hairline dividers. Empty → [EmptyState] hint.
 * - Bottom: lime "التالي · N أشخاص".
 * The canvas "أسماء محفوظة" (saved names) chips are a Pro feature and live on the Pro branch only.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.people.presentation

import com.billsplitter.app.core.ui.AppColors
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
        title = tr("مين معاك؟", "Who's with you?"),
        topBack = { onIntent(PeopleIntent.BackClicked) },
        bottomLabel = if (uiState.people.isEmpty()) tr("التالي", "Next") else tr("التالي · ${uiState.people.size} أشخاص", "Next · ${uiState.people.size} people"),
        onBottomClick = { onIntent(PeopleIntent.NextClicked) },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            AppField(uiState.nameInput, { onIntent(PeopleIntent.NameChanged(it)) }, tr("اسم الشخص", "Person's name"), Modifier.weight(1f))
            com.billsplitter.app.core.ui.SquareAddButton({ onIntent(PeopleIntent.AddClicked) })
        }
        if (uiState.people.isEmpty()) {
            EmptyState(AppIcon.Users, tr("مفيش أشخاص لسه", "No people yet"), tr("ضيف اسمك وأسماء صحابك.", "Add your name and your friends' names."))
        } else {
            com.billsplitter.app.core.ui.SplitCard(gap = 0.dp, padding = 16.dp) {
                uiState.people.forEachIndexed { i, p ->
                    if (i > 0) com.billsplitter.app.core.ui.RowDivider()
                    com.billsplitter.app.core.ui.ListRow(
                        title = p.name, caption = null,
                        leading = { InitialAvatar(p.name, i) },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            // "ده أنا": lime when this is you, outlined grey otherwise; one per bill.
                            com.billsplitter.app.core.ui.StatusChip(
                                tr("ده أنا", "That's me"),
                                if (p.isMe) com.billsplitter.app.core.ui.ChipKind.Lime else com.billsplitter.app.core.ui.ChipKind.Neutral,
                                Modifier.clickable { onIntent(PeopleIntent.MeClicked(p.id)) },
                            )
                            com.billsplitter.app.core.ui.AppIconView(
                                AppIcon.Close, size = 20.dp, tint = AppColors.Text2,
                                modifier = Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable { onIntent(PeopleIntent.RemoveClicked(p.id)) },
                            )
                            }
                        },
                    )
                }
            }
        }
    }
}

/** 42dp circle with the first letter of the name; tint cycles like the canvas. */
@Composable
private fun InitialAvatar(name: String, index: Int) {
    val (bg, fg) = when (index % 4) {
        0 -> AppColors.Action to AppColors.OnAction
        1 -> AppColors.Mint to AppColors.OnMint
        2 -> AppColors.Peach to AppColors.OnPeach
        else -> androidx.compose.ui.graphics.Color(0xFFE6ECF7) to androidx.compose.ui.graphics.Color(0xFF2B4C7E)
    }
    androidx.compose.foundation.layout.Box(
        Modifier.size(42.dp).clip(androidx.compose.foundation.shape.CircleShape).background(bg),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Text(name.trim().take(1), style = MaterialTheme.typography.titleMedium.copy(color = fg, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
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
