/**
 * GroupsScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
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
            GroupsUiEffect.Navigation.NavigateBack -> onNavigateBack()
        }
    }

    GroupsContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun GroupsContent(uiState: GroupsUiState, snackbar: SnackbarHostState, onIntent: (GroupsIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = tr("الجروبات", "Groups"), subtitle = tr("الناس اللي بتقسم معاهم", "People you split with"), tab = com.billsplitter.app.core.ui.AppTab.Groups) {
        if (uiState.signedIn) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            com.billsplitter.app.core.ui.PillButton(tr("انضم بكود", "Join with a code"), { onIntent(GroupsIntent.JoinClicked) }, Modifier.height(44.dp), style = com.billsplitter.app.core.ui.PillStyle.Ghost, icon = com.billsplitter.app.core.ui.AppIcon.Users)
        }
        when {
            !uiState.signedIn -> EmptyState(
                "🔐", tr("سجّل دخول الأول", "Sign in first"), tr("الجروبات بتحفظ المصاريف وبتخلّي كل واحد من أصحابك يشوف حسابه.", "Groups keep your expenses and let each friend see their balance."),
                action = tr("سجّل دخول / اعمل حساب", "Sign in / create account") to { onIntent(GroupsIntent.SignInClicked) },
            )
            uiState.isLoading && !uiState.loaded -> LoadingBlock()
            uiState.errorMessage != null && !uiState.loaded -> EmptyState(
                "📡", tr("مش قادر أحمّل الجروبات", "Can't load the groups"), uiState.errorMessage, action = tr("↩ جرّب تاني", "↩ Try again") to { onIntent(GroupsIntent.RetryClicked) },
            )
            else -> {
                if (uiState.showCreate) CreateCard(uiState, onIntent)
                if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
                uiState.groups.forEachIndexed { i, g -> GroupRow(g, i) { onIntent(GroupsIntent.GroupClicked(g.id)) } }
                if (!uiState.showCreate) {
                    // Canvas: dashed "new group" card.
                    val dash = AppColors.Border2
                    Column(
                        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                            .drawBehind { drawRoundRect(dash, cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))) }
                            .clickable { onIntent(GroupsIntent.NewGroupClicked) }.padding(18.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        com.billsplitter.app.core.ui.IconTile(com.billsplitter.app.core.ui.AppIcon.Plus, AppColors.Action, AppColors.OnAction)
                        Text(tr("جروب جديد", "New group"), style = MaterialTheme.typography.titleMedium)
                        Text(tr("لرحلة أو شقة أو شلة. ضيف المصروفات وكل واحد يعرف عليه كام.", "For a trip, a flat or a crew. Add expenses and everyone knows what they owe."), style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreateCard(uiState: GroupsUiState, onIntent: (GroupsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("اسم الجروب", "Group name"), style = MaterialTheme.typography.titleMedium)
            AppField(uiState.newName, { onIntent(GroupsIntent.NameChanged(it)) }, tr("مثلاً: رحلة الساحل", "e.g. Beach trip"), Modifier.fillMaxWidth())
            Text(tr("معاك كود دعوة؟ اضغط «ادخل بكود» بدل إنشاء جروب.", "Got an invite code? Tap «Join with a code» instead of creating a group."), style = MaterialTheme.typography.bodySmall)
            if (uiState.createError != null) InlineError(uiState.createError)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(tr("إلغاء", "Cancel"), { onIntent(GroupsIntent.CreateCancelled) }, Modifier.weight(1f))
                GoldButton(if (uiState.isCreating) "..." else tr("إنشاء", "Create"), { onIntent(GroupsIntent.CreateConfirmed) }, Modifier.weight(1f), enabled = !uiState.isCreating)
            }
        }
    }
}

@Composable
private fun GroupRow(group: GroupSummary, index: Int, onClick: () -> Unit) {
    val tiles = listOf(
        com.billsplitter.app.core.ui.AppIcon.Users to (AppColors.Mint to AppColors.OnMint),
        com.billsplitter.app.core.ui.AppIcon.Home to (AppColors.Peach to AppColors.OnPeach),
        com.billsplitter.app.core.ui.AppIcon.Receipt to (AppColors.Bg3 to AppColors.Text2),
        com.billsplitter.app.core.ui.AppIcon.Clock to (AppColors.Sky to AppColors.Blue),
    )
    val (icon, colors) = tiles[index % tiles.size]
    com.billsplitter.app.core.ui.SplitCard(modifier = Modifier.clickable(onClick = onClick), padding = 16.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            com.billsplitter.app.core.ui.IconTile(icon, colors.first, colors.second, size = 52.dp, iconSize = 24.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(tr("${group.memberCount} أعضاء", "${group.memberCount} members"), style = MaterialTheme.typography.bodySmall)
            }
            com.billsplitter.app.core.ui.AppIconView(com.billsplitter.app.core.ui.AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Text2)
        }
    }
}

@Preview
@Composable
private fun GroupsPreview() {
    AppTheme {
        GroupsContent(
            GroupsUiState(signedIn = true, loaded = true, groups = listOf(GroupSummary("1", tr("رحلة الساحل", "Beach trip"), "EGP", 4), GroupSummary("2", tr("الشقة", "The apartment"), "EGP", 3))),
            remember { SnackbarHostState() },
        ) {}
    }
}
