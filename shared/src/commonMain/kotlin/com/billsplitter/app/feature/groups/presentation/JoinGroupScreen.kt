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
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.SecTitle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.feature.groups.domain.model.InvitePreview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun JoinGroupScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGroup: () -> Unit,
    onNavigateToAuth: () -> Unit,
    viewModel: JoinGroupViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.onIntent(JoinGroupIntent.Started) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            JoinGroupUiEffect.Navigation.ToGroup -> onNavigateToGroup()
            JoinGroupUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            JoinGroupUiEffect.Navigation.NavigateBack -> onNavigateBack()
        }
    }

    JoinGroupContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun JoinGroupContent(uiState: JoinGroupUiState, snackbar: SnackbarHostState, onIntent: (JoinGroupIntent) -> Unit) {
    val preview = uiState.preview
    StepScaffold(
        snackbar = snackbar,
        onBack = { onIntent(JoinGroupIntent.BackClicked) },
        bottomLabel = when {
            preview == null -> null
            uiState.isJoining -> "جاري الانضمام..."
            preview.alreadyMember -> "افتح الجروب"
            else -> "انضم للجروب"
        },
        bottomEnabled = !uiState.isJoining,
        onBottomClick = { if (preview?.alreadyMember == true) onIntent(JoinGroupIntent.OpenGroupClicked) else onIntent(JoinGroupIntent.JoinClicked) },
    ) {
        SecTitle("🔗 الانضمام لجروب")
        when {
            !uiState.signedIn -> {
                if (uiState.code.isNotEmpty()) Hint("جاتلك دعوة بالكود ${InviteLinks.display(uiState.code)} — سجّل دخول عشان تكمّل.")
                EmptyState(
                    "🔐", "سجّل دخول الأول", "محتاج حساب عشان تنضم لجروب وتشوف حسابك فيه.",
                    action = "سجّل دخول / اعمل حساب" to { onIntent(JoinGroupIntent.SignInClicked) },
                )
            }
            uiState.isLoading -> LoadingBlock("بدوّر على الدعوة...")
            preview != null -> PreviewCard(preview)
            else -> {
                AppCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("اكتب كود الدعوة", style = MaterialTheme.typography.titleMedium)
                        AppField(
                            uiState.code, { onIntent(JoinGroupIntent.CodeChanged(it)) }, "مثال: K7M2-9QXP4A",
                            Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                        )
                        GoldButton("تحقق من الكود", { onIntent(JoinGroupIntent.CheckClicked) }, Modifier.fillMaxWidth(), enabled = uiState.code.isNotEmpty())
                    }
                }
                Hint("💡 الكود بتاخده من صاحب الجروب، أو بيتفتح تلقائي لو دوست على لينك الدعوة.")
            }
        }
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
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
