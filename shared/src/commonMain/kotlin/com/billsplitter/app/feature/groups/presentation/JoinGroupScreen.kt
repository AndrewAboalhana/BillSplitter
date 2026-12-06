package com.billsplitter.app.feature.groups.presentation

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
            snackbar = snackbar, title = "الانضمام لجروب",
            subtitle = if (uiState.code.isNotEmpty()) "جاتلك دعوة بالكود ${InviteLinks.display(uiState.code)}" else "سجّل دخولك الأول عشان تكمّل",
            bottomLabel = "سجّل دخول / اعمل حساب", onBottomClick = { onIntent(JoinGroupIntent.SignInClicked) },
            secondaryLabel = "رجوع", onBack = { onIntent(JoinGroupIntent.BackClicked) },
        ) { EmptyState(AppIcon.Users, "سجّل دخول الأول", "محتاج حساب عشان تنضم لجروب وتشوف حسابك فيه.") }
        invalid -> StepScaffold(
            snackbar = snackbar,
            bottomLabel = "جرّب كود تاني", onBottomClick = { onIntent(JoinGroupIntent.CheckClicked) },
            secondaryLabel = "رجوع", onBack = { onIntent(JoinGroupIntent.BackClicked) },
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                StateIllustration(AppIcon.Warning, AppColors.Blush, AppColors.Red)
                Text("اللينك مش شغال", style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
                Text("الدعوة منتهية أو الجروب مش موجود.", style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), textAlign = TextAlign.Center)
            }
            Banner(BannerKind.Error, uiState.errorMessage.orEmpty())
            LabeledField("كود الجروب") {
                AppField(uiState.code, { onIntent(JoinGroupIntent.CodeChanged(it)) }, "XXXX-XXXXXX", Modifier.fillMaxWidth(), isError = true)
            }
        }
        else -> StepScaffold(
            snackbar = snackbar,
            topBack = { onIntent(JoinGroupIntent.BackClicked) },
            title = "الانضمام لجروب",
            subtitle = if (preview == null) "اكتب كود الدعوة اللي جالك" else null,
            bottomLabel = when {
                preview == null -> "تحقق من الكود"
                uiState.isJoining -> "جاري الانضمام..."
                preview.alreadyMember -> "افتح الجروب"
                else -> "انضم للجروب"
            },
            bottomEnabled = !uiState.isJoining && !uiState.isLoading && (preview != null || uiState.code.isNotEmpty()),
            onBottomClick = {
                when {
                    preview == null -> onIntent(JoinGroupIntent.CheckClicked)
                    preview.alreadyMember -> onIntent(JoinGroupIntent.OpenGroupClicked)
                    else -> onIntent(JoinGroupIntent.JoinClicked)
                }
            },
            secondaryLabel = "رجوع", onBack = { onIntent(JoinGroupIntent.BackClicked) },
        ) {
            when {
                uiState.isLoading -> LoadingBlock("بدوّر على الدعوة...")
                preview != null -> PreviewCard(preview)
                else -> {
                    LabeledField("كود الجروب") {
                        AppField(uiState.code, { onIntent(JoinGroupIntent.CodeChanged(it)) }, "مثال: K7M2-9QXP4A", Modifier.fillMaxWidth())
                    }
                    Banner(BannerKind.Info, "الكود بتاخده من صاحب الجروب، أو بيتفتح تلقائي لو دوست على لينك الدعوة.")
                }
            }
            if (preview != null && uiState.errorMessage != null) Banner(BannerKind.Error, uiState.errorMessage)
        }
    }
}

@Composable
private fun PreviewCard(p: InvitePreview) {
    GoldPanel(strong = true) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(p.groupName, style = MaterialTheme.typography.titleLarge.copy(color = com.billsplitter.app.core.ui.AppColors.OnHero), textAlign = TextAlign.Center)
            Text("${p.memberCount} أعضاء", style = MaterialTheme.typography.bodySmall.copy(color = com.billsplitter.app.core.ui.AppColors.OnHero))
            when {
                p.alreadyMember -> Text("انت بالفعل عضو في الجروب ده.", style = MaterialTheme.typography.bodySmall.copy(color = com.billsplitter.app.core.ui.AppColors.OnHero))
                p.ghostName != null -> Text(
                    "الدعوة دي مخصوصة لـ \"${p.ghostName}\" — هتاخد مكانه بكل مصاريفه.",
                    style = MaterialTheme.typography.bodySmall.copy(color = com.billsplitter.app.core.ui.AppColors.OnHero), textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Preview
@Composable
private fun JoinPreview() {
    AppTheme {
        JoinGroupContent(
            JoinGroupUiState(signedIn = true, code = "K7M29QXP4A", preview = InvitePreview("g", "رحلة الساحل", 4, "Mina", alreadyMember = false)),
            remember { SnackbarHostState() },
        ) {}
    }
}
