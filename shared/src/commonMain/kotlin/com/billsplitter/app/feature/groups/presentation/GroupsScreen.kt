package com.billsplitter.app.feature.groups.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Avatar
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.ListCard
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.SecTitle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.clickableNoRipple
import com.billsplitter.app.feature.groups.domain.model.GroupSummary
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GroupsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGroup: () -> Unit,
    onNavigateToJoin: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: GroupsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.onIntent(GroupsIntent.Refresh) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            GroupsUiEffect.Navigation.ToGroup -> onNavigateToGroup()
            GroupsUiEffect.Navigation.ToJoin -> onNavigateToJoin()
            GroupsUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            GroupsUiEffect.Navigation.ToPro -> onNavigateToPro()
            GroupsUiEffect.Navigation.NavigateBack -> onNavigateBack()
        }
    }

    GroupsContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun GroupsContent(uiState: GroupsUiState, snackbar: SnackbarHostState, onIntent: (GroupsIntent) -> Unit) {
    if (uiState.showLimit) com.billsplitter.app.feature.pro.presentation.ProLimitDialog({ onIntent(GroupsIntent.UpgradeClicked) }, { onIntent(GroupsIntent.LimitDismissed) })
    StepScaffold(snackbar = snackbar, title = "الجروبات", subtitle = "اللي بتشاركهم المصاريف", tab = com.billsplitter.app.core.ui.AppTab.Groups) {
        when {
            !uiState.signedIn -> EmptyState(
                "🔐", "سجّل دخول الأول", "الجروبات بتحفظ المصاريف وبتخلّي كل واحد من أصحابك يشوف حسابه.",
                action = "سجّل دخول / اعمل حساب" to { onIntent(GroupsIntent.SignInClicked) },
            )
            uiState.isLoading && !uiState.loaded -> LoadingBlock()
            uiState.errorMessage != null && !uiState.loaded -> EmptyState(
                "📡", "مش قادر أحمّل الجروبات", uiState.errorMessage, action = "↩ جرّب تاني" to { onIntent(GroupsIntent.RetryClicked) },
            )
            else -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton("جروب جديد", { onIntent(GroupsIntent.NewGroupClicked) }, Modifier.weight(1f))
                    GhostButton("ادخل بكود", { onIntent(GroupsIntent.JoinClicked) }, Modifier.weight(1f))
                }
                if (uiState.showCreate) CreateCard(uiState, onIntent)
                if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
                if (uiState.groups.isEmpty()) {
                    EmptyState(
                        "🧾", "لسه معندكش جروبات",
                        "اعمل جروب لرحلة أو شقة أو شلة، وضيف المصاريف وكل واحد يعرف عليه كام.",
                    )
                } else {
                    uiState.groups.forEach { GroupRow(it) { onIntent(GroupsIntent.GroupClicked(it.id)) } }
                }
            }
        }
    }
}

@Composable
private fun CreateCard(uiState: GroupsUiState, onIntent: (GroupsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("اسم الجروب", style = MaterialTheme.typography.titleMedium)
            AppField(uiState.newName, { onIntent(GroupsIntent.NameChanged(it)) }, "مثلاً: رحلة الساحل", Modifier.fillMaxWidth())
            Text("معاك كود دعوة؟ اضغط «ادخل بكود» بدل إنشاء جروب.", style = MaterialTheme.typography.bodySmall)
            if (uiState.createError != null) InlineError(uiState.createError)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("إلغاء", { onIntent(GroupsIntent.CreateCancelled) }, Modifier.weight(1f))
                GoldButton(if (uiState.isCreating) "..." else "إنشاء", { onIntent(GroupsIntent.CreateConfirmed) }, Modifier.weight(1f), enabled = !uiState.isCreating)
            }
        }
    }
}

@Composable
private fun GroupRow(group: GroupSummary, onClick: () -> Unit) {
    com.billsplitter.app.core.ui.PersonRow(
        avatar = group.name.take(1).ifBlank { "👥" },
        colorIndex = group.id.hashCode().let { if (it < 0) -it else it },
        name = group.name,
        caption = "${group.memberCount} أعضاء",
        trailing = null,
        onClick = onClick,
    )
}

@Preview
@Composable
private fun GroupsPreview() {
    AppTheme {
        GroupsContent(
            GroupsUiState(signedIn = true, loaded = true, groups = listOf(GroupSummary("1", "رحلة الساحل", "EGP", 4), GroupSummary("2", "الشقة", "EGP", 3))),
            remember { SnackbarHostState() },
        ) {}
    }
}
