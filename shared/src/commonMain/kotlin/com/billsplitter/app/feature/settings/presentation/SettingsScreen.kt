/**
 * SettingsScreen — "حسابي" tab (canvas "Split — New Identity" › Settings).
 *
 * - Signed in: header row (58dp lime initial avatar, name 20sp, email); forest scan strip "مسحات الفواتير النهارده"
 *   with "x من y" and a lime progress bar (peach + reset note when exhausted). Signed out: sign-in empty state.
 * - Language card: "اللغة · Language" segmented العربية / English.
 * - Theme card: "المظهر" segmented تلقائي / فاتح / غامق.
 * - List card: InstaPay address row (signed in; tap → editor dialog), AI consent (tap to withdraw), privacy policy.
 * - Bottom row: ghost "خروج" + peach "امسح الحساب", each behind a confirm dialog.
 * The canvas "Pro" badge on the header is Pro-branch only.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settings.presentation

import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.size
import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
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
    onNavigateToProfile: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToPro: () -> Unit,
    onNavigateToMemories: () -> Unit,
    /** «بيتنا» is open for this user. */
    homeEnabled: Boolean = false,
    onNavigateToHome: () -> Unit = {},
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
            SettingsUiEffect.Navigation.ToHome -> onNavigateToHome()
            SettingsUiEffect.Navigation.ToProfile -> onNavigateToProfile()
            is SettingsUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is SettingsUiEffect.Ui.OpenUrl -> runCatching { uriHandler.openUri(effect.url) }
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) { viewModel.onIntent(SettingsIntent.Shown) }
    SettingsContent(uiState, snackbar, homeEnabled, viewModel::onIntent)
}

/** Language names stay in their own language so users can always find theirs. */
@Composable
private fun LanguageCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            com.billsplitter.app.core.ui.AppIconView(com.billsplitter.app.core.ui.AppIcon.Info, size = 18.dp, tint = AppColors.Gold)
            Text("اللغة · Language", style = MaterialTheme.typography.titleMedium)
        }
        val langs = listOf(AppLanguage.Ar, AppLanguage.En)
        com.billsplitter.app.core.ui.SegmentedControl(listOf("العربية", "English"), langs.indexOf(uiState.language), Modifier.fillMaxWidth()) { onIntent(SettingsIntent.LanguageSelected(langs[it])) }
    }
}

@Composable
private fun ThemeCard(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit) {
    com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            com.billsplitter.app.core.ui.AppIconView(com.billsplitter.app.core.ui.AppIcon.Sliders, size = 18.dp, tint = AppColors.Gold)
            Text(tr("المظهر", "Appearance"), style = MaterialTheme.typography.titleMedium)
        }
        val modes = listOf(ThemeMode.System, ThemeMode.Light, ThemeMode.Dark)
        com.billsplitter.app.core.ui.SegmentedControl(listOf(tr("تلقائي", "Auto"), tr("فاتح", "Light"), tr("غامق", "Dark")), modes.indexOf(uiState.theme), Modifier.fillMaxWidth()) { onIntent(SettingsIntent.ThemeSelected(modes[it])) }
    }
}

/** Address shared with group mates so they can pay you through InstaPay. */
/** Canvas: InstaPay is a row in the list card; tapping opens this small editor (save closes it). */
@Composable
private fun InstapayDialog(uiState: SettingsUiState, onIntent: (SettingsIntent) -> Unit, onClose: () -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(tr("عنوان إنستاباي", "InstaPay address"), style = MaterialTheme.typography.titleLarge)
            Text(tr("بيظهر لأعضاء جروباتك عشان يدفعولك بسهولة. سيبه فاضي لو مش عايز تشاركه.", "Shown to your group members so they can pay you easily. Leave it empty if you don't want to share it."), style = MaterialTheme.typography.bodySmall)
            AppField(uiState.instapayText, { onIntent(SettingsIntent.InstapayChanged(it)) }, tr("مثال: name@instapay", "e.g. name@instapay"), Modifier.fillMaxWidth())
            com.billsplitter.app.core.ui.PillButton(
                if (uiState.isSavingInstapay) tr("جاري الحفظ...", "Saving...") else tr("احفظ", "Save"),
                { if (uiState.instapayText.trim() != uiState.instapaySaved) onIntent(SettingsIntent.InstapaySaveClicked); onClose() },
                Modifier.fillMaxWidth(),
            )
            com.billsplitter.app.core.ui.TextLink(tr("إلغاء", "Cancel"), onClose, Modifier.fillMaxWidth(), color = AppColors.Text2)
        }
    }
}

@Composable
private fun SettingsContent(uiState: SettingsUiState, snackbar: SnackbarHostState, homeEnabled: Boolean = false, onIntent: (SettingsIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = if (uiState.user == null) tr("حسابي", "Account") else null, tab = com.billsplitter.app.core.ui.AppTab.Settings) {
        when {
            uiState.isLoading -> LoadingBlock(tr("جاري حذف الحساب...", "Deleting account..."))
            uiState.user == null -> EmptyState(
                emoji = "🔐",
                title = tr("مش مسجّل دخول", "Not signed in"),
                detail = tr("سجّل دخول عشان تمسح الفواتير بالـ AI وتعمل جروبات وتدعو أصحابك.", "Sign in to scan receipts with AI, create groups and invite your friends."),
                action = tr("سجّل دخول / اعمل حساب", "Sign in / create account") to { onIntent(SettingsIntent.SignInClicked) },
            )
            else -> SignedInHeader(uiState.user, uiState.avatarUrl, uiState.quota) { onIntent(SettingsIntent.ProfileClicked) }
        }
        if (uiState.user != null && !uiState.isLoading && (uiState.isPro || uiState.proEnabled)) ProCard(uiState.isPro, onIntent)
        LanguageCard(uiState, onIntent)
        ThemeCard(uiState, onIntent)
        var editInstapay by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        if (editInstapay) InstapayDialog(uiState, onIntent) { editInstapay = false }
        if (uiState.errorMessage != null) InlineError(uiState.errorMessage)

        com.billsplitter.app.core.ui.SplitCard(gap = 0.dp, padding = 16.dp) {
            if (uiState.user != null) {
                com.billsplitter.app.core.ui.SettingsRow(
                    com.billsplitter.app.core.ui.AppIcon.Calc, tr("عنوان إنستاباي", "InstaPay address"),
                    uiState.instapaySaved.ifBlank { tr("ضيف عنوانك علشان صحابك يدفعولك", "Add yours so friends can pay you") },
                ) { editInstapay = true }
                com.billsplitter.app.core.ui.RowDivider()
            }
            if (uiState.user != null && homeEnabled) {
                com.billsplitter.app.core.ui.SettingsRow(
                    com.billsplitter.app.core.ui.AppIcon.Home, tr("بيتنا", "Home"), tr("إيه اللي يبعتلك إشعار", "What sends you a notification"),
                    com.billsplitter.app.core.ui.LocalFeatureTag.current(com.billsplitter.app.feature.update.domain.model.Flags.HOME_SHOPPING),
                ) { onIntent(SettingsIntent.HomeClicked) }
                com.billsplitter.app.core.ui.RowDivider()
            }
            if (uiState.aiConsentGiven) {
                com.billsplitter.app.core.ui.SettingsRow(com.billsplitter.app.core.ui.AppIcon.Check, tr("موافقة الذكاء الاصطناعي", "AI consent"), tr("مفعّلة · دوس علشان تسحبها", "On · tap to withdraw")) { onIntent(SettingsIntent.RevokeConsentClicked) }
                com.billsplitter.app.core.ui.RowDivider()
            }
            if (uiState.supportEmail.isNotBlank()) {
                com.billsplitter.app.core.ui.SettingsRow(com.billsplitter.app.core.ui.AppIcon.Bell, tr("ابعتلنا رأيك", "Send feedback"), tr("مشكلة أو فكرة؟ قولنا", "A problem or an idea? Tell us")) { onIntent(SettingsIntent.FeedbackClicked) }
                com.billsplitter.app.core.ui.RowDivider()
            }
            if (uiState.storeUrl.isNotBlank()) {
                com.billsplitter.app.core.ui.SettingsRow(com.billsplitter.app.core.ui.AppIcon.Sparkle, tr("قيّم Split", "Rate Split"), tr("تقييمك بيفرق معانا", "Your rating helps a lot")) { onIntent(SettingsIntent.RateClicked) }
                com.billsplitter.app.core.ui.RowDivider()
            }
            com.billsplitter.app.core.ui.SettingsRow(com.billsplitter.app.core.ui.AppIcon.Info, tr("سياسة الخصوصية", "Privacy policy"), tr("مش بنحفظ صورة الفاتورة ولا بنسجّلها", "We never store or log your receipt photo")) { onIntent(SettingsIntent.PrivacyPolicyClicked) }
        }
        if (uiState.user != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                com.billsplitter.app.core.ui.PillButton(tr("خروج", "Sign out"), { onIntent(SettingsIntent.SignOutClicked) }, Modifier.weight(1f), style = com.billsplitter.app.core.ui.PillStyle.Ghost)
                com.billsplitter.app.core.ui.PillButton(tr("امسح الحساب", "Delete account"), { onIntent(SettingsIntent.DeleteAccountClicked) }, Modifier.weight(1f), style = com.billsplitter.app.core.ui.PillStyle.Danger)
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
            tr("حسابك هيتمسح ومينفعش يرجع. مصاريفك في الجروبات هتفضل ظاهرة لأصحابك باسمك عشان الحسابات تفضل مظبوطة.", "Your account will be deleted and can't be recovered. Your expenses in groups stay visible to your friends under your name so the balances stay correct.") +
                // Deleting the account does not stop store billing (App Review 5.1.1(v)).
                if (uiState.isPro) tr("\n\nاشتراك Pro مش بيقف لوحده: الغيه من المتجر الأول عشان متتخصمش.", "\n\nThis doesn't cancel your Pro subscription: cancel it in the store first so you aren't charged again.") else "",
            tr("امسح حسابي", "Delete my account"),
            { onIntent(SettingsIntent.DeleteAccountConfirmed) }, { onIntent(SettingsIntent.DialogDismissed) }, danger = true,
        )
    }
}

@Composable
private fun SignedInHeader(user: AuthUser, avatarUrl: String?, quota: ScanQuota?, onProfile: () -> Unit) {
    // Tapping the header opens "حسابي" (profile).
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clickable(onClick = onProfile).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        com.billsplitter.app.feature.profile.presentation.AvatarImage(avatarUrl, user.displayName, 58.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(user.displayName, style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            Text(user.email, style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tr("بروفايلك", "Your profile"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Gold, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                // Forward chevron (AppIconView points it left in Arabic, right in English).
                com.billsplitter.app.core.ui.AppIconView(com.billsplitter.app.core.ui.AppIcon.ChevronLeft, size = 14.dp, tint = AppColors.Gold)
            }
        }
    }
    // Canvas: forest strip with today's scan count.
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Hero).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (quota == null) {
            Text(tr("مش قادر أحمّل عدد المسحات دلوقتي — هيظهر لما النت يرجع.", "Can't load the scan count right now — it will show when you're back online."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero))
        } else {
            Row(Modifier.fillMaxWidth()) {
                Text(tr("مسحات الفواتير النهارده", "Receipt scans today"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero), modifier = Modifier.weight(1f))
                Text(tr("${quota.used} من ${quota.limit}", "${quota.used} of ${quota.limit}"), style = MaterialTheme.typography.bodySmall.copy(color = if (quota.exhausted) androidx.compose.ui.graphics.Color(0xFFFFB59F) else AppColors.Action, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
            }
            val shape = RoundedCornerShape(4.dp)
            Box(Modifier.fillMaxWidth().height(8.dp).clip(shape).background(AppColors.OnHero.copy(alpha = 0.15f))) {
                Box(Modifier.fillMaxWidth(if (quota.limit == 0) 0f else (quota.used.toFloat() / quota.limit).coerceIn(0f, 1f)).height(8.dp).clip(shape).background(if (quota.exhausted) androidx.compose.ui.graphics.Color(0xFFFFB59F) else AppColors.Action))
            }
            if (quota.exhausted) Text(tr("خلّصت الحد — بيتجدد 12 بالليل بتوقيت القاهرة.", "Limit reached — resets at midnight Cairo time."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
        }
    }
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

/**
 * Pro card (canvas ProStatus): forest card, lime crown tile + "Pro" chip.
 * Free → what Pro adds + lime "جرّب Pro". Pro → "مشترك" + "ذكرياتي" row + "إدارة الاشتراك".
 */
@Composable
private fun ProCard(isPro: Boolean, onIntent: (SettingsIntent) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(24.dp)).background(AppColors.Hero).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            com.billsplitter.app.core.ui.IconTile(com.billsplitter.app.core.ui.AppIcon.Sparkle, AppColors.Action, AppColors.OnAction, size = 44.dp, iconSize = 20.dp)
            Column(Modifier.weight(1f)) {
                Text(if (isPro) tr("إنت مشترك في Pro", "You're on Pro") else tr("Split Pro", "Split Pro"), style = MaterialTheme.typography.titleMedium.copy(color = AppColors.OnHero, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                Text(
                    if (isPro) tr("جروبات من غير حد · 30 مسح في اليوم · فواتير بستايلك", "Unlimited groups · 30 scans a day · styled receipts")
                    else tr("جروبات أكتر، مسح أكتر، وأسماء محفوظة", "More groups, more scans and saved names"),
                    style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f)),
                )
            }
            com.billsplitter.app.core.ui.StatusChip("Pro", com.billsplitter.app.core.ui.ChipKind.Lime)
        }
        if (isPro) {
            com.billsplitter.app.core.ui.PillButton(tr("ذكرياتي", "My memories"), { onIntent(SettingsIntent.MemoriesClicked) }, Modifier.fillMaxWidth())
            com.billsplitter.app.core.ui.TextLink(tr("إدارة الاشتراك", "Manage subscription"), { onIntent(SettingsIntent.ProClicked) }, color = AppColors.Action)
        } else com.billsplitter.app.core.ui.PillButton(tr("جرّب Pro", "Try Pro"), { onIntent(SettingsIntent.ProClicked) }, Modifier.fillMaxWidth())
    }
}
