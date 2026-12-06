package com.billsplitter.app.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Avatar
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.DangerButton
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.feature.settings.domain.model.ThemeMode
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.SecTitle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.feature.auth.domain.model.AuthUser
import com.billsplitter.app.feature.scan.domain.model.ScanQuota
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToPro: () -> Unit,
    onNavigateToMemories: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            SettingsUiEffect.Navigation.NavigateBack -> onNavigateBack()
            SettingsUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            SettingsUiEffect.Navigation.ToPro -> onNavigateToPro()
            SettingsUiEffect.Navigation.ToMemories -> onNavigateToMemories()
            is SettingsUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is SettingsUiEffect.Ui.OpenUrl -> runCatching { uriHandler.openUri(effect.url) }
        }
    }

    SettingsContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun ProCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (uiState.isPro) "Pro 👑 — مشترك" else "الخطة المجانية", style = MaterialTheme.typography.titleLarge)
            Text(
                if (uiState.isPro) "جروبات غير محدودة وأسماء محفوظة وفواتير روشة." else "3 فواتير في اليوم وجروب واحد. مع Pro: جروبات غير محدودة وأسماء محفوظة وفواتير روشة.",
                style = MaterialTheme.typography.bodySmall,
            )
            GhostButton("🖼 ذكرياتي", { onIntent(SettingsIntent.MemoriesClicked) }, Modifier.fillMaxWidth())
            if (uiState.isPro) GhostButton("إدارة الاشتراك", { onIntent(SettingsIntent.ProClicked) }, Modifier.fillMaxWidth())
            else GoldButton("جرّب Pro", { onIntent(SettingsIntent.ProClicked) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ThemeCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("المظهر", style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.System to "تلقائي", ThemeMode.Light to "فاتح", ThemeMode.Dark to "داكن").forEach { (mode, label) ->
                    val modifier = Modifier.weight(1f)
                    if (uiState.theme == mode) GoldButton(label, { onIntent(SettingsIntent.ThemeSelected(mode)) }, modifier)
                    else GhostButton(label, { onIntent(SettingsIntent.ThemeSelected(mode)) }, modifier)
                }
            }
        }
    }
}

/** Address shared with group mates so they can pay you through InstaPay. */
@Composable
private fun InstapayCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("عنوان InstaPay", style = MaterialTheme.typography.titleLarge)
            Text("بيظهر لأعضاء جروباتك عشان يدفعولك بسهولة. سيبه فاضي لو مش عايز تشاركه.", style = MaterialTheme.typography.bodySmall)
            AppField(uiState.instapayText, { onIntent(SettingsIntent.InstapayChanged(it)) }, "مثال: name@instapay", Modifier.fillMaxWidth())
            SoftButton(
                if (uiState.isSavingInstapay) "جاري الحفظ..." else "حفظ",
                { if (uiState.instapayText.trim() != uiState.instapaySaved) onIntent(SettingsIntent.InstapaySaveClicked) },
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsContent(uiState: SettingsUiState, snackbar: SnackbarHostState, onIntent: (SettingsIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = "الحساب", tab = com.billsplitter.app.core.ui.AppTab.Settings) {
        ProCard(uiState, onIntent)
        ThemeCard(uiState, onIntent)
        when {
            uiState.isLoading -> LoadingBlock("جاري حذف الحساب...")
            uiState.user == null -> EmptyState(
                emoji = "🔐",
                title = "مش مسجّل دخول",
                detail = "سجّل دخول عشان تمسح الفواتير بالـ AI وتعمل جروبات وتدعو أصحابك.",
                action = "سجّل دخول / اعمل حساب" to { onIntent(SettingsIntent.SignInClicked) },
            )
            else -> {
                SignedInSection(uiState.user, uiState.quota, onIntent)
                InstapayCard(uiState, onIntent)
            }
        }
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)

        Text("الخصوصية", style = MaterialTheme.typography.titleMedium)
        AppCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "صورة الفاتورة بتتبعت مرة واحدة للمعالجة بالـ AI عن طريق سيرفرنا، ومبنخزنهاش ولا بنسجّلها.",
                    style = MaterialTheme.typography.bodySmall,
                )
                if (uiState.aiConsentGiven) GhostButton("إلغاء موافقة الـ AI", { onIntent(SettingsIntent.RevokeConsentClicked) }, Modifier.fillMaxWidth())
                GhostButton("سياسة الخصوصية", { onIntent(SettingsIntent.PrivacyPolicyClicked) }, Modifier.fillMaxWidth())
            }
        }
    }

    if (uiState.showSignOutConfirm) {
        ConfirmDialog("تسجيل الخروج؟", "هتفضل جروباتك محفوظة وتقدر تسجّل دخول في أي وقت.", "خروج",
            { onIntent(SettingsIntent.SignOutConfirmed) }, { onIntent(SettingsIntent.DialogDismissed) })
    }
    if (uiState.showDeleteConfirm) {
        ConfirmDialog(
            "تمسح حسابك نهائياً؟",
            "حسابك هيتمسح ومينفعش يرجع. مصاريفك في الجروبات هتفضل ظاهرة لأصحابك باسمك عشان الحسابات تفضل مظبوطة.",
            "امسح حسابي",
            { onIntent(SettingsIntent.DeleteAccountConfirmed) }, { onIntent(SettingsIntent.DialogDismissed) }, danger = true,
        )
    }
}

@Composable
private fun SignedInSection(user: AuthUser, quota: ScanQuota?, onIntent: (SettingsIntent) -> Unit) {
    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(user.displayName.take(1).ifBlank { "👤" }, user.id.hashCode().let { if (it < 0) -it else it })
            Column(Modifier.weight(1f)) {
                Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                Text(user.email, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("📷 مسحات الفواتير النهارده", style = MaterialTheme.typography.titleMedium)
            if (quota == null) {
                Text("مش قادر أحمّل الرقم دلوقتي — هيظهر لما النت يرجع.", style = MaterialTheme.typography.bodySmall)
            } else {
                Text("استخدمت ${quota.used} من ${quota.limit}", style = MaterialTheme.typography.bodySmall)
                val shape = RoundedCornerShape(6.dp)
                Box(Modifier.fillMaxWidth().height(8.dp).clip(shape).background(AppColors.Bg3)) {
                    Box(
                        Modifier.fillMaxWidth(if (quota.limit == 0) 0f else (quota.used.toFloat() / quota.limit).coerceIn(0f, 1f))
                            .height(8.dp).clip(shape).background(if (quota.exhausted) AppColors.Red else AppColors.Gold),
                    )
                }
                if (quota.exhausted) Hint("خلّصت الحد — بيتجدد 12 بالليل بتوقيت القاهرة. تقدر دلوقتي تدخل الأصناف يدوي.")
            }
        }
    }
    GhostButton("تسجيل الخروج", { onIntent(SettingsIntent.SignOutClicked) }, Modifier.fillMaxWidth())
    DangerButton("مسح الحساب", { onIntent(SettingsIntent.DeleteAccountClicked) }, Modifier.fillMaxWidth())
}

@Preview
@Composable
private fun SettingsPreview() {
    AppTheme {
        SettingsContent(
            SettingsUiState(user = AuthUser("1", "andrew@example.com", "Andrew"), quota = ScanQuota(3, 5), aiConsentGiven = true),
            remember { SnackbarHostState() },
        ) {}
    }
}
