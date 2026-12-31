/**
 * ProfileScreen — own profile (canvas "Split — New Identity" › Profile).
 *
 * - Free: theme ground; avatar + name + @username + email; stats card (مصاريف / جروبات / صحاب); links card
 *   (لينك الدفع، شارك لينك بروفايلك، QR); forest "خلّي بروفايلك روش" Pro upsell.
 * - Pro: dark identity ground; "PRO MEMBER" card (accent, shine, level ring, title, stats); "شارك كارتك" + QR +
 *   pay; private month card ("ليك إنت بس"); lime streak card; badges.
 * Settings (language, theme, sign out, delete) stay in the Settings tab.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHost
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.platform.toPngBytes
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SettingsRow
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.ToastPill
import com.billsplitter.app.feature.profile.domain.model.MyProfile
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
    onNavigateToPro: () -> Unit,
    onNavigateToAnalysis: () -> Unit,
    onNavigateToPublicProfile: (String) -> Unit,
    viewModel: ProfileViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val share = koinInject<PlatformShare>()
    val cardLayer = rememberGraphicsLayer()
    LaunchedEffect(Unit) { viewModel.onIntent(ProfileIntent.Load) }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ProfileUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ProfileUiEffect.Navigation.ToEdit -> onNavigateToEdit()
            ProfileUiEffect.Navigation.ToAnalysis -> onNavigateToAnalysis()
            ProfileUiEffect.Navigation.ToPro -> onNavigateToPro()
            is ProfileUiEffect.Navigation.ToPublicProfile -> onNavigateToPublicProfile(effect.username)
            is ProfileUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is ProfileUiEffect.Ui.ShareText -> share.shareText(effect.text)
            is ProfileUiEffect.Ui.ShareCardImage -> scope.launch {
                val png = runCatching { cardLayer.toImageBitmap().toPngBytes() }.getOrNull()
                if (png != null) share.shareImage(png, effect.text) else share.shareText(effect.text)
            }
            ProfileUiEffect.Ui.PickPhoto -> Unit
        }
    }

    val profile = uiState.profile
    when {
        profile != null && uiState.isPro -> ProProfileContent(profile, uiState, snackbar, viewModel::onIntent)
        else -> FreeProfileContent(uiState, snackbar, viewModel::onIntent)
    }
    if (profile != null && uiState.showQr) {
        ProfileQrDialog(profile, onShare = { viewModel.onIntent(ProfileIntent.ShareLinkClicked) }, onPickUsername = viewModel::pickUsername, onClose = { viewModel.onIntent(ProfileIntent.SheetDismissed) })
    }
    if (profile != null && uiState.showShareCard) {
        ShareCardDialog(
            profile, cardLayer,
            onShare = { viewModel.onIntent(ProfileIntent.SheetDismissed); scope.launch {
                val png = runCatching { cardLayer.toImageBitmap().toPngBytes() }.getOrNull()
                val text = viewModel.shareCardText()
                if (png != null) share.shareImage(png, text) else share.shareText(text)
            } },
            onClose = { viewModel.onIntent(ProfileIntent.SheetDismissed) },
        )
    }
}

// ───────────────────────── Free ─────────────────────────

@Composable
private fun FreeProfileContent(uiState: ProfileUiState, snackbar: SnackbarHostState, onIntent: (ProfileIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar, title = tr("حسابي", "My profile"), topBack = { onIntent(ProfileIntent.BackClicked) },
        topAction = { CircleAction(AppIcon.Sliders, tr("تعديل", "Edit"), AppColors.Bg3, AppColors.Text) { onIntent(ProfileIntent.EditClicked) } },
    ) {
        val p = uiState.profile
        when {
            p == null && uiState.isLoading -> LoadingBlock()
            p == null -> InlineError(uiState.errorMessage ?: tr("حصلت مشكلة", "Something went wrong"))
            else -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AvatarImage(p.avatarUrl, p.name, 84.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(p.name, color = AppColors.Text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                    Text(p.username?.let { "@$it" } ?: tr("لسه مختارتش @username", "No @username yet"), color = AppColors.Text2, fontSize = 13.sp)
                    p.email?.takeIf { it.isNotBlank() }?.let { Text(it, color = AppColors.Text2, fontSize = 12.sp) }
                }
                SplitCard {
                    StatRow(
                        listOf(
                            localDigits(p.stats.expenses) to tr("مصروف", "expenses"),
                            localDigits(p.groups) to tr("جروبات", "groups"),
                            localDigits(p.friends) to tr("صاحب", "friends"),
                        ),
                        ink = AppColors.Text, ink2 = AppColors.Text2, line = AppColors.Border,
                    )
                }
                SplitCard(gap = 0.dp, padding = 16.dp) {
                    if (uiState.analysisEnabled) {
                        SettingsRow(AppIcon.TrendUp, tr("تحليلك", "Your insights"), tr("صرفت كام، وليه، وراح فين", "How much, why, and where it went"), com.billsplitter.app.core.ui.LocalFeatureTag.current(com.billsplitter.app.feature.update.domain.model.Flags.ANALYSIS)) { onIntent(ProfileIntent.AnalysisClicked) }
                        RowDivider()
                    }
                    SettingsRow(AppIcon.Calc, tr("لينك الدفع", "Payment link"), p.instapay.ifBlank { tr("ضيف إنستاباي علشان صحابك يدفعولك", "Add InstaPay so friends can pay you") }) { onIntent(ProfileIntent.PayLinkClicked) }
                    RowDivider()
                    SettingsRow(AppIcon.Share, tr("شارك لينك بروفايلك", "Share your profile link"), p.username?.let { com.billsplitter.app.core.deeplink.ProfileLinks.display(it) } ?: tr("اختار @username الأول", "Pick a @username first")) { onIntent(ProfileIntent.ShareLinkClicked) }
                    RowDivider()
                    SettingsRow(AppIcon.Tag, tr("كود QR بتاعك", "Your QR code"), tr("صاحبك يصوّره ويضيفك", "A friend scans it to add you")) { onIntent(ProfileIntent.QrClicked) }
                }
                if (uiState.searchEnabled) FindFriendField(uiState.search, onIntent)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Hero).clickable { onIntent(ProfileIntent.UpsellClicked) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("👑", fontSize = 26.sp)
                    Column(Modifier.weight(1f)) {
                        Text(tr("خلّي بروفايلك روش", "Make your profile stand out"), color = AppColors.OnHero, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(tr("كارت عضوية، لقب، مستوى، شارات وإحصائياتك — مع Pro", "Member card, title, level, badges and stats — with Pro"), color = AppColors.OnHero.copy(alpha = 0.75f), fontSize = 12.sp)
                    }
                    AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Action)
                }
            }
        }
    }
}

// ───────────────────────── Pro ─────────────────────────

@Composable
private fun ProProfileContent(p: MyProfile, ui: ProfileUiState, snackbar: SnackbarHostState, onIntent: (ProfileIntent) -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalProAccent provides p.accent) { ProProfileBody(p, ui, snackbar, onIntent) }
}

@Composable
private fun ProProfileBody(p: MyProfile, ui: ProfileUiState, snackbar: SnackbarHostState, onIntent: (ProfileIntent) -> Unit) {
    Box(Modifier.fillMaxSize().background(accentGround(p.accent))) {
        Box(Modifier.size(360.dp).offset(140.dp, (-140).dp).clip(CircleShape).background(accentGlow(p.accent)))
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleAction(AppIcon.ChevronLeft, tr("رجوع", "Back"), proSurface(), AppColors.ProInk, mirror = true) { onIntent(ProfileIntent.BackClicked) }
                Text(tr("حسابي", "My profile"), Modifier.weight(1f), color = AppColors.ProInk, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                CircleAction(AppIcon.Sliders, tr("تعديل", "Edit"), proSurface(), AppColors.ProInk) { onIntent(ProfileIntent.EditClicked) }
            }
            ProMemberCard(p.accent) {
                ProCardHeader()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LevelAvatar(p.avatarUrl, p.name, p.stats.level, p.stats.levelProgress)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.name, color = AppColors.CardInk, fontWeight = FontWeight.Bold, fontSize = if (p.name.length > 12) 19.sp else 24.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        p.title?.let { Text(it.label, color = AppColors.Action, fontSize = 14.sp, fontWeight = FontWeight.Medium) }
                        Text(handleLine(p.username, p.since), color = AppColors.CardInk2, fontSize = 12.sp)
                    }
                }
                StatRow(
                    listOf(
                        localDigits(p.stats.expenses) to tr("مصروف", "expenses"),
                        localDigits(p.groups) to tr("جروبات", "groups"),
                        localDigits(p.friends) to tr("صاحب", "friends"),
                    ),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).height(50.dp).clip(CircleShape).background(AppColors.Action).clickable { onIntent(if (ui.shareCardEnabled) ProfileIntent.ShareCardClicked else ProfileIntent.ShareLinkClicked) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconView(AppIcon.Share, size = 18.dp, tint = AppColors.OnAction)
                    Spacer(Modifier.size(8.dp))
                    Text(tr("شارك كارتك", "Share your card"), color = AppColors.OnAction, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LabeledAction("▦", tr("كود QR بتاعي", "My QR code"), Modifier.weight(1f)) { onIntent(ProfileIntent.QrClicked) }
                LabeledAction("💳", if (p.instapay.isBlank()) tr("ضيف لينك الدفع", "Add payment link") else tr("لينك الدفع", "Payment link"), Modifier.weight(1f)) { onIntent(ProfileIntent.PayLinkClicked) }
            }
            if (ui.searchEnabled) FindFriendField(ui.search, onIntent)
            MonthCard(p)
            if (ui.analysisEnabled) SplitCard(padding = 8.dp) { SettingsRow(AppIcon.TrendUp, tr("تحليلك", "Your insights"), tr("صرفت كام، وليه، وراح فين", "How much, why, and where it went"), com.billsplitter.app.core.ui.LocalFeatureTag.current(com.billsplitter.app.feature.update.domain.model.Flags.ANALYSIS)) { onIntent(ProfileIntent.AnalysisClicked) } }
            StreakCard(p.stats.streak)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("شاراتك", "Your badges"), Modifier.weight(1f), color = AppColors.ProInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(tr("${localDigits(p.stats.badgesGot)} من ${localDigits(p.stats.badges.size)}", "${p.stats.badgesGot} of ${p.stats.badges.size}"), color = AppColors.Gold, fontSize = 12.sp)
            }
            BadgesRow(p.stats.badges, onDark = true)
            Spacer(Modifier.height(8.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp)) { ToastPill(it.visuals.message) }
    }
}

@Composable
private fun MonthCard(p: MyProfile) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(proSurface()).border(1.dp, proLine(), RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("الشهر ده بتاعك", "Your month"), Modifier.weight(1f), color = AppColors.ProInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text("🔒 " + tr("ليك إنت بس", "Only you"), color = AppColors.ProInk2, fontSize = 11.sp)
        }
        Text(localDigits(p.monthCents / 100), color = AppColors.Gold, fontWeight = FontWeight.Bold, fontSize = 30.sp)
        val diff = monthDiffPercent(p.monthCents, p.prevMonthCents)
        Text(
            tr("ج.م نصيبك", "EGP your share") + (diff?.let { tr(" · ${if (it <= 0) "↓" else "↑"} ${localDigits(kotlin.math.abs(it))}٪ عن الشهر اللي فات", " · ${if (it <= 0) "↓" else "↑"} ${kotlin.math.abs(it)}% vs last month") } ?: ""),
            color = AppColors.ProInk2, fontSize = 12.sp,
        )
        p.topPartner?.let { partner ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(proSurface()).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppIconView(AppIcon.Users, size = 18.dp, tint = AppColors.Gold)
                Column {
                    Text(partner, color = AppColors.ProInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(tr("شريكك في القسمة", "Your split partner"), color = AppColors.ProInk2, fontSize = 11.sp)
                }
            }
        }
    }
}

/** % change vs last month (null when there's nothing to compare). */
internal fun monthDiffPercent(now: Long, prev: Long): Int? =
    if (prev <= 0L) null else (((now - prev) * 100) / prev).toInt()

@Composable
private fun StreakCard(streak: Int) {
    val pulse = rememberInfiniteTransition().animateFloat(1f, 1.12f, infiniteRepeatable(tween(900), RepeatMode.Reverse)).value
    val next = listOf(4, 8, 12, 26, 52).firstOrNull { it > streak }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Action).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("🔥", Modifier.scale(if (streak > 0) pulse else 1f), fontSize = 28.sp)
        Column(Modifier.weight(1f)) {
            Text(
                if (streak > 0) tr("${localDigits(streak)} أسابيع ورا بعض!", "$streak weeks in a row!") else tr("ابدأ سلسلتك النهارده", "Start your streak today"),
                color = AppColors.OnAction, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            )
            Text(
                next?.let { tr("بتقسم كل أسبوع · ${localDigits(it - streak)} كمان للهدف الجاي", "Splitting every week · ${it - streak} more to the next goal") }
                    ?: tr("سلسلة أسطورية", "Legendary streak"),
                color = AppColors.OnAction.copy(alpha = 0.8f), fontSize = 12.sp,
            )
        }
    }
}

@Composable
internal fun CircleAction(icon: AppIcon, label: String, fill: Color, tint: Color, size: androidx.compose.ui.unit.Dp = 44.dp, mirror: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(fill).clickable(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        // AppIconView already turns ChevronLeft into "forward" per language; a back button flips it (as StepScaffold does).
        AppIconView(icon, Modifier.scale(if (mirror) -1f else 1f, 1f), size = 20.dp, tint = tint)
    }
}

@Composable
private fun LabeledAction(glyph: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(48.dp).clip(CircleShape).background(proSurface()).border(1.dp, proLine(), CircleShape).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(glyph, color = AppColors.Gold, fontSize = 16.sp)
        Spacer(Modifier.size(8.dp))
        Text(label, color = AppColors.ProInk, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    }
}

/** "دوّر على صاحبك" — exact @username only (no browsing). */
@Composable
private fun FindFriendField(value: String, onIntent: (ProfileIntent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(proSurface()).border(1.dp, proLine(), CircleShape).padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("@", color = AppColors.Gold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(tr("دوّر على صاحبك بالـ username", "Find a friend by username"), color = AppColors.Text2, fontSize = 14.sp)
            androidx.compose.foundation.text.BasicTextField(
                value, { onIntent(ProfileIntent.SearchChanged(it)) }, Modifier.fillMaxWidth(), singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = AppColors.Text, fontSize = 15.sp, textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(AppColors.Gold),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search, autoCorrectEnabled = false),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onIntent(ProfileIntent.SearchSubmitted) }),
            )
        }
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(AppColors.Action).clickable { onIntent(ProfileIntent.SearchSubmitted) }
                .semantics { contentDescription = tr("دوّر", "Search") },
            contentAlignment = Alignment.Center,
        ) { AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.OnAction) }
    }
}
