/**
 * JoinGroupScreen — "انضم لجروب" (canvas "Split — New Identity" › Join group).
 *
 * - Top bar: back circle + title.
 * - Forest preview card (after the code resolves): lime users tile, group name, "N أعضاء", and a lime-tinted note
 *   when the invite is reserved for a name-only member ("هتاخد مكانه بكل مصروفاته") or you're already a member.
 * - "كود الدعوة" field (centred) + hint "بتاخد الكود من صاحب الجروب…".
 * - Bottom: "تحقق من الكود" → "انضم للجروب" / "افتح الجروب".
 * - Signed out → sign-in state; invalid/expired code → warning state with the field to try another code.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.StateIllustration
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.feature.groups.domain.model.InvitePreview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun JoinGroupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGroup: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: JoinGroupViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.onIntent(JoinGroupIntent.Started) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            JoinGroupUiEffect.Navigation.ToGroup -> onNavigateToGroup()
            JoinGroupUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            JoinGroupUiEffect.Navigation.ToPro -> onNavigateToPro()
            JoinGroupUiEffect.Navigation.NavigateBack -> onNavigateBack()
        }
    }

    JoinGroupContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun JoinGroupContent(uiState: JoinGroupUiState, snackbar: SnackbarHostState, onIntent: (JoinGroupIntent) -> Unit) {
    if (uiState.showLimit) com.billsplitter.app.feature.pro.presentation.ProLimitDialog({ onIntent(JoinGroupIntent.UpgradeClicked) }, { onIntent(JoinGroupIntent.LimitDismissed) })
    val preview = uiState.preview
    val invalid = uiState.signedIn && preview == null && !uiState.isLoading && uiState.errorMessage != null
    when {
        !uiState.signedIn -> StepScaffold(
            snackbar = snackbar, title = tr("انضم لجروب", "Join a group"),
            subtitle = if (uiState.code.isNotEmpty()) tr("جاتلك دعوة بالكود ${InviteLinks.display(uiState.code)}", "You got an invite with the code ${InviteLinks.display(uiState.code)}") else tr("سجّل دخولك الأول عشان تكمّل", "Sign in first to continue"),
            bottomLabel = tr("سجّل دخول / اعمل حساب", "Sign in / create account"), onBottomClick = { onIntent(JoinGroupIntent.SignInClicked) },
            secondaryLabel = tr("رجوع", "Back"), onBack = { onIntent(JoinGroupIntent.BackClicked) },
        ) { EmptyState(AppIcon.Users, tr("سجّل دخول الأول", "Sign in first"), tr("محتاج حساب عشان تنضم لجروب وتشوف حسابك فيه.", "You need an account to join a group and see your balance in it.")) }
        invalid -> StepScaffold(
            snackbar = snackbar,
            bottomLabel = tr("جرّب كود تاني", "Try another code"), onBottomClick = { onIntent(JoinGroupIntent.CheckClicked) },
            secondaryLabel = tr("رجوع", "Back"), onBack = { onIntent(JoinGroupIntent.BackClicked) },
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                StateIllustration(AppIcon.Warning, AppColors.Blush, AppColors.Red)
                Text(tr("اللينك مش شغال", "The link isn't working"), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text(tr("الدعوة منتهية أو الجروب مش موجود.", "The invite has expired or the group doesn't exist."), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), textAlign = TextAlign.Center)
            }
            Banner(BannerKind.Error, uiState.errorMessage.orEmpty())
            LabeledField(tr("كود الجروب", "Group code")) {
                AppField(uiState.code, { onIntent(JoinGroupIntent.CodeChanged(it)) }, "XXXX-XXXXXX", Modifier.fillMaxWidth(), isError = true)
            }
        }
        else -> StepScaffold(
            snackbar = snackbar,
            topBack = { onIntent(JoinGroupIntent.BackClicked) },
            title = tr("انضم لجروب", "Join a group"),
            subtitle = if (preview == null) tr("اكتب كود الدعوة اللي جالك", "Enter the invite code you received") else null,
            bottomLabel = when {
                preview == null -> tr("تحقق من الكود", "Check the code")
                uiState.isJoining -> tr("جاري الانضمام...", "Joining...")
                preview.alreadyMember -> tr("افتح الجروب", "Open the group")
                else -> tr("انضم للجروب", "Join the group")
            },
            bottomEnabled = !uiState.isJoining && !uiState.isLoading && (preview != null || uiState.code.isNotEmpty()),
            onBottomClick = {
                when {
                    preview == null -> onIntent(JoinGroupIntent.CheckClicked)
                    preview.alreadyMember -> onIntent(JoinGroupIntent.OpenGroupClicked)
                    else -> onIntent(JoinGroupIntent.JoinClicked)
                }
            },
        ) {
            when {
                uiState.isLoading -> LoadingBlock(tr("بدوّر على الدعوة...", "Looking for the invite..."))
                else -> {
                    // Canvas: forest preview card (when the code resolved) above the code field and hint.
                    if (preview != null) PreviewCard(preview)
                    LabeledField(tr("كود الدعوة", "Invite code")) {
                        AppField(uiState.code, { onIntent(JoinGroupIntent.CodeChanged(it)) }, "K7M2-9QXP4A", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                    Text(tr("بتاخد الكود من صاحب الجروب، أو بيتفتح لوحده من اللينك.", "Get the code from the group owner, or it opens by itself from the link."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
            if (preview != null && uiState.errorMessage != null) Banner(BannerKind.Error, uiState.errorMessage)
        }
    }
}

@Composable
private fun PreviewCard(p: InvitePreview) {
    com.billsplitter.app.core.ui.HeroCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            com.billsplitter.app.core.ui.IconTile(AppIcon.Users, AppColors.Action, AppColors.OnAction, size = 64.dp, iconSize = 30.dp)
            Text(p.groupName, style = MaterialTheme.typography.titleLarge.copy(color = AppColors.OnHero), textAlign = TextAlign.Center)
            Text(tr("${p.memberCount} أعضاء", "${p.memberCount} members") + (p.inviterName?.let { tr(" · $it عازمك", " · $it invited you") } ?: ""), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
            val note = when {
                p.alreadyMember -> tr("انت بالفعل عضو في الجروب ده.", "You're already a member of this group.")
                p.ghostName != null -> tr("الدعوة دي محجوزة لـ \"${p.ghostName}\" — هتاخد مكانه بكل مصاريفه.", "This invite is reserved for \"${p.ghostName}\" — you'll take their place with all their expenses.")
                else -> null
            }
            if (note != null) Text(
                note, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Action), textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(AppColors.Action.copy(alpha = 0.12f)).padding(10.dp),
            )
        }
    }
}

@Preview
@Composable
private fun JoinPreview() {
    AppTheme {
        JoinGroupContent(
            JoinGroupUiState(signedIn = true, code = "K7M29QXP4A", preview = InvitePreview("g", tr("رحلة الساحل", "Beach trip"), 4, "Mina", alreadyMember = false)),
            remember { SnackbarHostState() },
        ) {}
    }
}
