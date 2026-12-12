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
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.feature.settings.domain.model.AppLanguage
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
            Text(if (uiState.isPro) tr("Pro 👑 — مشترك", "Pro 👑 — subscribed") else tr("الخطة المجانية", "Free plan"), style = MaterialTheme.typography.titleLarge)
            Text(
                if (uiState.isPro) tr("جروبات غير محدودة وأسماء محفوظة وفواتير روشة.", "Unlimited groups, saved names and fancy receipts.") else tr("3 فواتير في اليوم وجروب واحد. مع Pro: جروبات غير محدودة وأسماء محفوظة وفواتير روشة.", "3 scans a day and one group. With Pro: unlimited groups, saved names and fancy receipts."),
                style = MaterialTheme.typography.bodySmall,
            )
            GhostButton(tr("🖼 ذكرياتي", "🖼 My memories"), { onIntent(SettingsIntent.MemoriesClicked) }, Modifier.fillMaxWidth())
            if (uiState.isPro) GhostButton(tr("إدارة الاشتراك", "Manage subscription"), { onIntent(SettingsIntent.ProClicked) }, Modifier.fillMaxWidth())
            else GoldButton(tr("جرّب Pro", "Try Pro"), { onIntent(SettingsIntent.ProClicked) }, Modifier.fillMaxWidth())
        }
    }
}

/** Language names stay in their own language so users can always find theirs. */
@Composable
private fun LanguageCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("اللغة", "Language"), style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(AppLanguage.Ar to "العربية", AppLanguage.En to "English").forEach { (lang, label) ->
                    val modifier = Modifier.weight(1f)
                    if (uiState.language == lang) GoldButton(label, { onIntent(SettingsIntent.LanguageSelected(lang)) }, modifier)
                    else GhostButton(label, { onIntent(SettingsIntent.LanguageSelected(lang)) }, modifier)
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("المظهر", "Appearance"), style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.System to tr("تلقائي", "Auto"), ThemeMode.Light to tr("فاتح", "Light"), ThemeMode.Dark to tr("داكن", "Dark")).forEach { (mode, label) ->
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
            Text(tr("عنوان InstaPay", "InstaPay address"), style = MaterialTheme.typography.titleLarge)
            Text(tr("بيظهر لأعضاء جروباتك عشان يدفعولك بسهولة. سيبه فاضي لو مش عايز تشاركه.", "Shown to your group members so they can pay you easily. Leave it empty if you don't want to share it."), style = MaterialTheme.typography.bodySmall)
            AppField(uiState.instapayText, { onIntent(SettingsIntent.InstapayChanged(it)) }, tr("مثال: name@instapay", "e.g. name@instapay"), Modifier.fillMaxWidth())
            SoftButton(
                if (uiState.isSavingInstapay) tr("جاري الحفظ...", "Saving...") else tr("حفظ", "Save"),
                { if (uiState.instapayText.trim() != uiState.instapaySaved) onIntent(SettingsIntent.InstapaySaveClicked) },
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsContent(uiState: SettingsUiState, snackbar: SnackbarHostState, onIntent: (SettingsIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = tr("الحساب", "Account"), tab = com.billsplitter.app.core.ui.AppTab.Settings) {
        ProCard(uiState, onIntent)
        LanguageCard(uiState, onIntent)
        ThemeCard(uiState, onIntent)
        when {
            uiState.isLoading -> LoadingBlock(tr("جاري حذف الحساب...", "Deleting account..."))
            uiState.user == null -> EmptyState(
                emoji = "🔐",
                title = tr("مش مسجّل دخول", "Not signed in"),
                detail = tr("سجّل دخول عشان تمسح الفواتير بالـ AI وتعمل جروبات وتدعو أصحابك.", "Sign in to scan receipts with AI, create groups and invite your friends."),
                action = tr("سجّل دخول / اعمل حساب", "Sign in / create account") to { onIntent(SettingsIntent.SignInClicked) },
            )
            else -> {
                SignedInSection(uiState.user, uiState.quota, onIntent)
                InstapayCard(uiState, onIntent)
            }
        }
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)

        Text(tr("الخصوصية", "Privacy"), style = MaterialTheme.typography.titleMedium)
        AppCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr("صورة الفاتورة بتتبعت مرة واحدة للمعالجة بالـ AI عن طريق سيرفرنا، ومبنخزنهاش ولا بنسجّلها.", "Your receipt photo is sent once for AI processing through our server, and we don't store or log it."),
                    style = MaterialTheme.typography.bodySmall,
                )
                if (uiState.aiConsentGiven) GhostButton(tr("إلغاء موافقة الـ AI", "Withdraw AI consent"), { onIntent(SettingsIntent.RevokeConsentClicked) }, Modifier.fillMaxWidth())
                GhostButton(tr("سياسة الخصوصية", "Privacy policy"), { onIntent(SettingsIntent.PrivacyPolicyClicked) }, Modifier.fillMaxWidth())
            }
        }
    }

    if (uiState.showSignOutConfirm) {
        ConfirmDialog(tr("تسجيل الخروج؟", "Sign out?"), tr("هتفضل جروباتك محفوظة وتقدر تسجّل دخول في أي وقت.", "Your groups stay saved and you can sign in anytime."), tr("خروج", "Sign out"),
            { onIntent(SettingsIntent.SignOutConfirmed) }, { onIntent(SettingsIntent.DialogDismissed) })
    }
    if (uiState.showDeleteConfirm) {
        ConfirmDialog(
            tr("تمسح حسابك نهائياً؟", "Delete your account permanently?"),
            tr("حسابك هيتمسح ومينفعش يرجع. مصاريفك في الجروبات هتفضل ظاهرة لأصحابك باسمك عشان الحسابات تفضل مظبوطة.", "Your account will be deleted and can't be recovered. Your expenses in groups stay visible to your friends under your name so the balances stay correct."),
            tr("امسح حسابي", "Delete my account"),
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
            Text(tr("📷 مسحات الفواتير النهارده", "📷 Receipt scans today"), style = MaterialTheme.typography.titleMedium)
            if (quota == null) {
                Text(tr("مش قادر أحمّل الرقم دلوقتي — هيظهر لما النت يرجع.", "Can't load the number right now — it will show when you're back online."), style = MaterialTheme.typography.bodySmall)
            } else {
                Text(tr("استخدمت ${quota.used} من ${quota.limit}", "Used ${quota.used} of ${quota.limit}"), style = MaterialTheme.typography.bodySmall)
                val shape = RoundedCornerShape(6.dp)
                Box(Modifier.fillMaxWidth().height(8.dp).clip(shape).background(AppColors.Bg3)) {
                    Box(
                        Modifier.fillMaxWidth(if (quota.limit == 0) 0f else (quota.used.toFloat() / quota.limit).coerceIn(0f, 1f))
                            .height(8.dp).clip(shape).background(if (quota.exhausted) AppColors.Red else AppColors.Gold),
                    )
                }
                if (quota.exhausted) Hint(tr("خلّصت الحد — بيتجدد 12 بالليل بتوقيت القاهرة. تقدر دلوقتي تدخل الأصناف يدوي.", "You've hit the limit — it resets at midnight Cairo time. You can enter items manually for now."))
            }
        }
    }
    GhostButton(tr("تسجيل الخروج", "Sign out"), { onIntent(SettingsIntent.SignOutClicked) }, Modifier.fillMaxWidth())
    DangerButton(tr("مسح الحساب", "Delete account"), { onIntent(SettingsIntent.DeleteAccountClicked) }, Modifier.fillMaxWidth())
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
