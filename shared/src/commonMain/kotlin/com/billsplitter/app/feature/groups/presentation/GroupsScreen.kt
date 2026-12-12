/**
 * GroupsScreen — "الجروبات" tab + "جروب جديد" (canvas "Split — New Identity" › Groups / New group).
 *
 * - Header: "الجروبات" + "الناس اللي بتقسم معاهم", white "انضم بكود" pill at the end (signed in only).
 * - Group cards: 52dp tile of the group's own icon (GroupIcons), name, "N أعضاء", and my balance
 *   chip (+ mint, − peach, "متسوّي" grey). Tap → GroupDetail.
 * - Dashed "جروب جديد" card (lime plus tile + copy) → [NewGroupContent] full screen.
 * - Signed out → sign-in empty state; load error → retry state.
 * The canvas "free plan has one group" forest note belongs to the Pro branch.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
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
    if (uiState.showCreate) { NewGroupContent(uiState, snackbar, onIntent); return }
    StepScaffold(snackbar = snackbar, tab = com.billsplitter.app.core.ui.AppTab.Groups) {
        // Header: title + subtitle at the start, white "انضم بكود" pill at the end (canvas).
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr("الجروبات", "Groups"), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                Text(tr("الناس اللي بتقسم معاهم", "People you split with"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
            }
            if (uiState.signedIn) Row(
                Modifier.height(44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp)).background(AppColors.Card)
                    .clickable { onIntent(GroupsIntent.JoinClicked) }.padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                com.billsplitter.app.core.ui.AppIconView(com.billsplitter.app.core.ui.AppIcon.Users, size = 16.dp)
                Text(tr("انضم بكود", "Join with code"), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
            }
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
                if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
                uiState.groups.forEachIndexed { i, g -> GroupRow(g, i, uiState.balances[g.id]) { onIntent(GroupsIntent.GroupClicked(g.id)) } }
                run {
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

/**
 * Canvas "New group": top back circle + "جروب جديد", "اسم الجروب" label + field, the 4-icon picker
 * (sparkle / home / receipt / activity, forest ring on the chosen one), invite-code hint, forest "اعمل الجروب".
 */
@Composable
private fun NewGroupContent(uiState: GroupsUiState, snackbar: SnackbarHostState, onIntent: (GroupsIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar,
        title = tr("جروب جديد", "New group"),
        topBack = { onIntent(GroupsIntent.CreateCancelled) },
        bottomLabel = if (uiState.isCreating) "..." else tr("اعمل الجروب", "Create group"),
        bottomForest = true,
        bottomEnabled = !uiState.isCreating && uiState.newName.isNotBlank(),
        onBottomClick = { onIntent(GroupsIntent.CreateConfirmed) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("اسم الجروب", "Group name"), style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
            AppField(uiState.newName, { onIntent(GroupsIntent.NameChanged(it)) }, tr("مثلاً: رحلة الساحل", "e.g. Beach trip"), Modifier.fillMaxWidth())
        }
        // Icon picker: four tinted 52dp tiles; the chosen one gets a 2.5dp forest ring with a 2dp gap.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            com.billsplitter.app.core.ui.GroupIcon.entries.forEach { gi ->
                val selected = gi.key == uiState.newIcon
                Box(
                    Modifier.border(2.5.dp, if (selected) AppColors.Hero else androidx.compose.ui.graphics.Color.Transparent, androidx.compose.foundation.shape.RoundedCornerShape(22.dp))
                        .padding(4.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp)).clickable { onIntent(GroupsIntent.IconPicked(gi.key)) },
                ) { com.billsplitter.app.core.ui.GroupIconTile(gi) }
            }
        }
        Text(tr("معاك كود دعوة؟ دوس «انضم بكود» بدل ما تعمل جروب.", "Got an invite code? Tap «Join with code» instead of creating a group."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
        if (uiState.createError != null) InlineError(uiState.createError)
    }
}

@Composable
private fun GroupRow(group: GroupSummary, @Suppress("UNUSED_PARAMETER") index: Int, balanceCents: Long?, onClick: () -> Unit) {
    com.billsplitter.app.core.ui.SplitCard(modifier = Modifier.clickable(onClick = onClick), padding = 16.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            com.billsplitter.app.core.ui.GroupIconTile(com.billsplitter.app.core.ui.GroupIcon.of(group.icon))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(
                    tr("${group.memberCount} أعضاء", "${group.memberCount} members") +
                        (group.expenseCount?.let { n -> " · " + if (n == 1) tr("مصروف واحد", "1 expense") else tr("$n مصروفات", "$n expenses") } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            // Balance chip: mint "+ x" owed to me, peach "− x" I owe, grey "متسوّي" settled; nothing while loading.
            when {
                balanceCents == null -> Unit
                balanceCents > 0 -> com.billsplitter.app.core.ui.StatusChip("+ ${(balanceCents / 100)}", com.billsplitter.app.core.ui.ChipKind.Owed)
                balanceCents < 0 -> com.billsplitter.app.core.ui.StatusChip("− ${(-balanceCents / 100)}", com.billsplitter.app.core.ui.ChipKind.Owe)
                else -> com.billsplitter.app.core.ui.StatusChip(tr("متسوّي", "Settled"), com.billsplitter.app.core.ui.ChipKind.Neutral)
            }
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
