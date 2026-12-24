/**
 * ProScreen — two canvas artboards ("Split — New Identity"):
 *
 * 1. "Split Pro" paywall (free users) — full forest screen:
 *    - top: translucent round close (→ back) + lime "استرجع المشتريات";
 *    - decoration: teal disc + tilted lime bar + lime sparkle;
 *    - "Split Pro" 30sp + tagline; five lime-tinted icon rows (groups, saved names, themed receipts, memories, 30 scans);
 *    - two plan cards (yearly | monthly): selected = 2dp lime border, other = faint border; yearly carries the lime
 *      "وفّر N٪" badge computed from store prices; a plan missing in the store simply isn't shown;
 *    - lime CTA "جرّب N أيام ببلاش" (or "اشترك في Pro") for the selected plan, then "بعد كده PRICE / سنة|شهر",
 *      note "تقدر تلغي في أي وقت من المتجر".
 *    - Not signed in → CTA "سجّل دخول" (subscription must belong to an account). No product → explanatory note.
 *
 * 2. "اشتراكك" status (Pro, or a pending payment) — light screen:
 *    - forest hero card (teal disc, lime sparkle, "انت مشترك في Pro", renew / canceled-until date, perks line);
 *    - pending card: "الدفع لسه معلّق" + grey "⏳ مستني" chip, note, ghost "اتأكد من الدفع";
 *    - white rows card: manage in store, restore purchases; muted cancellation note.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.pro.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.ProPlan
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ChipKind
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SettingsRow
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StatusChip
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.StripKind
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ProScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    viewModel: ProViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ProUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ProUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            is ProUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is ProUiEffect.Ui.OpenUrl -> runCatching { uriHandler.openUri(effect.url) }
        }
    }

    if (uiState.pro.isPro || uiState.pending) StatusContent(uiState, snackbar, viewModel::onIntent)
    else PaywallContent(uiState, snackbar, viewModel::onIntent)
}

private val LimeTint = AppColors.Action.copy(alpha = 0.15f)

/** Canvas "Split Pro" — the forest paywall. */
@Composable
private fun PaywallContent(uiState: ProUiState, snackbar: SnackbarHostState, onIntent: (ProIntent) -> Unit) {
    Box(Modifier.fillMaxSize().background(AppColors.Hero)) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(AppColors.OnHero.copy(alpha = 0.1f)).clickable { onIntent(ProIntent.BackClicked) },
                    contentAlignment = Alignment.Center,
                ) { AppIconView(AppIcon.Close, size = 20.dp, tint = AppColors.OnHero) }
                Spacer(Modifier.weight(1f))
                Text(
                    tr("استرجع المشتريات", "Restore purchases"),
                    style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Action, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onIntent(ProIntent.RestoreClicked) }.padding(6.dp),
                )
            }
            // Decoration: teal disc, tilted lime bar, lime sparkle.
            Box(Modifier.fillMaxWidth().height(100.dp)) {
                Box(Modifier.align(Alignment.TopStart).offset(x = 40.dp).size(110.dp).clip(CircleShape).background(AppColors.Accent.copy(alpha = 0.6f)))
                Box(Modifier.align(Alignment.TopStart).offset(x = 120.dp, y = (-10).dp).size(30.dp, 120.dp).rotate(-18f).clip(RoundedCornerShape(15.dp)).background(AppColors.Action))
                AppIconView(AppIcon.Sparkle, size = 28.dp, tint = AppColors.Action, modifier = Modifier.align(Alignment.TopEnd).offset(x = (-30).dp, y = 18.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Split Pro", style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero, fontSize = 30.sp, fontWeight = FontWeight.Bold))
                Text(
                    uiState.subtitle ?: tr("كل اللي محتاجه علشان تقسم مع كل الناس، طول السنة.", "Everything you need to split with everyone, all year."),
                    style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero.copy(alpha = 0.8f), fontSize = 15.sp, lineHeight = 24.sp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Perk(AppIcon.Users, tr("جروبات بلا حدود", "Unlimited groups"))
                Perk(AppIcon.Sparkle, tr("بروفايل Pro روش: كارت عضوية، لقب، مستوى وشارات", "A Pro profile: member card, title, level and badges"))
                Perk(AppIcon.Check, tr("أسماء صحابك محفوظة", "Your friends' names saved"))
                Perk(AppIcon.Receipt, tr("فواتير بثيمات وأنيميشن", "Receipts with themes and animation"))
                Perk(AppIcon.Image, tr("ذكريات وملخّص السنة", "Memories and year recap"))
                Perk(AppIcon.Camera, tr("٣٠ مسحة في اليوم", "30 scans a day"))
            }
            Spacer(Modifier.weight(1f))
            if (uiState.errorMessage != null) InfoStrip(uiState.errorMessage, StripKind.Error)
            val p = uiState.product
            when {
                !uiState.signedIn -> {
                    Note(tr("سجّل دخول الأول علشان اشتراكك يتحفظ على حسابك ويرجعلك على أي جهاز.", "Sign in first so your subscription is saved to your account and follows you to any device."))
                    PillButton(tr("سجّل دخول / اعمل حساب", "Sign in / create account"), { onIntent(ProIntent.SignInClicked) }, Modifier.fillMaxWidth().height(54.dp))
                }
                uiState.products.isEmpty() && uiState.productLoaded -> Note(tr("الاشتراك مش متاح على جهازك دلوقتي.", "Subscriptions aren't available on your device right now."))
                else -> {
                    PlanCards(uiState, onIntent)
                    PillButton(
                        when {
                            uiState.purchasing -> tr("جاري المعالجة…", "Processing…")
                            p?.trialDays != null -> tr("جرّب ${p.trialDays} أيام ببلاش", "Try ${p.trialDays} days free")
                            else -> tr("اشترك في Pro", "Subscribe to Pro")
                        },
                        { onIntent(ProIntent.SubscribeClicked) },
                        Modifier.fillMaxWidth().height(54.dp),
                        enabled = !uiState.purchasing && p != null,
                    )
                    // App Review 3.1.2: the price, the period and that it renews by itself must be plain to see.
                    if (p != null) Text(
                        if (p.trialDays != null) tr("${p.trialDays} أيام ببلاش، وبعدها ${p.price} كل ${p.plan.periodAr()}", "${p.trialDays} days free, then ${p.price} per ${p.plan.periodEn()}")
                        else tr("${p.price} كل ${p.plan.periodAr()}", "${p.price} per ${p.plan.periodEn()}"),
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                    )
                    Note(tr("بيتجدد لوحده لحد ما تلغيه. الغيه في أي وقت من المتجر، قبل ميعاد التجديد بـ 24 ساعة على الأقل.", "Renews automatically until you cancel. Cancel anytime in the store, at least 24 hours before it renews."))
                }
            }
            LegalLinks()
        }
        // Same toast as every other screen (ToastPill uses theme tokens → right in dark and light).
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 16.dp, start = 20.dp, end = 20.dp)) { data ->
            Box(Modifier.fillMaxWidth()) { com.billsplitter.app.core.ui.ToastPill(data.visuals.message) }
        }
    }
}

@Composable
private fun Perk(icon: AppIcon, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(LimeTint), contentAlignment = Alignment.Center) {
            AppIconView(icon, size = 18.dp, tint = AppColors.Action)
        }
        Text(text, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero, fontSize = 15.sp))
    }
}

private fun ProPlan.periodAr() = if (this == ProPlan.Yearly) "سنة" else "شهر"
private fun ProPlan.periodEn() = if (this == ProPlan.Yearly) "year" else "month"

/** Canvas plan grid: yearly first (RTL → right), monthly second; skeleton cards while the store loads. */
@Composable
private fun PlanCards(uiState: ProUiState, onIntent: (ProIntent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(ProPlan.Yearly, ProPlan.Monthly).forEach { plan ->
            val product = uiState.plan(plan)
            if (product != null || !uiState.productLoaded) PlanCard(
                label = if (plan == ProPlan.Yearly) tr("سنوي", "Yearly") else tr("شهري", "Monthly"),
                price = product?.price ?: "…",
                selected = product != null && uiState.product?.plan == plan,
                badge = if (plan == ProPlan.Yearly) uiState.yearlySavingPercent?.let { tr("وفّر $it٪", "Save $it%") } else null,
                modifier = Modifier.weight(1f),
            ) { onIntent(ProIntent.PlanSelected(plan)) }
        }
    }
}

@Composable
private fun PlanCard(label: String, price: String, selected: Boolean, badge: String?, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.padding(top = 11.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .border(if (selected) 2.dp else 1.5.dp, if (selected) AppColors.Action else AppColors.OnHero.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                .clickable(onClick = onClick).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f), fontSize = 12.sp))
            Text(price, maxLines = 1, style = MaterialTheme.typography.titleMedium.copy(color = AppColors.OnHero, fontSize = 18.sp, fontWeight = FontWeight.Bold))
        }
        if (badge != null) StatusChip(badge, ChipKind.Lime, Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = (-11).dp))
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.65f), fontSize = 12.sp),
    )
}

/** Canvas "اشتراكك" — Pro status / pending payment. */
@Composable
private fun StatusContent(uiState: ProUiState, snackbar: SnackbarHostState, onIntent: (ProIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = tr("اشتراكك", "Your subscription"), topBack = { onIntent(ProIntent.BackClicked) }) {
        if (uiState.pro.isPro) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Hero)) {
                Box(Modifier.align(Alignment.TopEnd).offset(x = 40.dp, y = (-40).dp).size(140.dp).clip(CircleShape).background(AppColors.Accent.copy(alpha = 0.55f)))
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIconView(AppIcon.Sparkle, size = 24.dp, tint = AppColors.Action)
                    Text(tr("انت مشترك في Pro", "You're on Pro"), style = MaterialTheme.typography.titleLarge.copy(color = AppColors.OnHero, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    uiState.pro.expiresDate?.let {
                        Text(
                            if (uiState.pro.status == "canceled") tr("ملغي — شغّال لحد $it", "Canceled — active until $it") else tr("بيتجدد في $it", "Renews on $it"),
                            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f), fontSize = 13.sp),
                        )
                    }
                    Text(tr("جروبات بلا حدود · بروفايل Pro · أسماء محفوظة · فواتير مميزة", "Unlimited groups · Pro profile · Saved names · Special receipts"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero, fontSize = 13.sp))
                }
            }
        }
        if (uiState.pending) SplitCard(gap = 10.dp) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("الدفع لسه معلّق", "Payment pending"), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                StatusChip(tr("⏳ مستني", "⏳ Waiting"), ChipKind.Neutral)
            }
            Text(
                tr("Pro هيشتغل أول ما المتجر يأكّد الدفع (ممكن لحد ٤٨ ساعة لو دفعت من رصيد الموبايل).", "Pro starts as soon as the store confirms the payment (up to 48 hours if you paid with phone credit)."),
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp, lineHeight = 21.sp),
            )
            PillButton(tr("اتأكد من الدفع", "Check payment"), { onIntent(ProIntent.RestoreClicked) }, Modifier.fillMaxWidth().height(54.dp), style = PillStyle.Ghost, enabled = !uiState.purchasing)
        }
        if (uiState.errorMessage != null) InfoStrip(uiState.errorMessage, StripKind.Error)
        SplitCard(gap = 0.dp, padding = 16.dp) {
            SettingsRow(AppIcon.Share, tr("إدارة الاشتراك في المتجر", "Manage subscription in the store")) { onIntent(ProIntent.ManageClicked) }
            RowDivider()
            SettingsRow(AppIcon.Clock, tr("استرجع المشتريات", "Restore purchases")) { onIntent(ProIntent.RestoreClicked) }
        }
        Text(
            tr("الإلغاء من المتجر. لو لغيت، Pro بيفضل شغال لحد آخر فترة دفعتها.", "Cancel from the store. If you cancel, Pro stays on until the end of the period you paid for."),
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp, lineHeight = 19.sp),
        )
    }
}

/**
 * Subscription legal links (App Store 3.1.2 / Play subscriptions policy): terms of use + privacy policy.
 * iOS uses Apple's standard EULA; Android uses Google Play's terms.
 */
@Composable
private fun LegalLinks() {
    val uri = LocalUriHandler.current
    val platform = org.koin.compose.koinInject<com.billsplitter.app.core.app.AppInfo>().platform
    val terms = if (platform == "ios") "https://www.apple.com/legal/internet-services/itunes/dev/stdeula/" else "https://play.google.com/about/play-terms/"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Text(
            tr("شروط الاستخدام", "Terms of use"),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f), textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
            modifier = Modifier.clickable { runCatching { uri.openUri(terms) } }.padding(6.dp),
        )
        Text("·", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.5f)), modifier = Modifier.padding(vertical = 6.dp))
        Text(
            tr("سياسة الخصوصية", "Privacy policy"),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f), textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline),
            modifier = Modifier.clickable { runCatching { uri.openUri("https://andrewaboalhana.github.io/BillSplitter/privacy-policy.html") } }.padding(6.dp),
        )
    }
}
