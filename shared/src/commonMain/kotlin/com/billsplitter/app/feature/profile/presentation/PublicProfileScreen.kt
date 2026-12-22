/**
 * PublicProfileScreen — a friend's profile (canvas "Profile — Public").
 *
 * Pro owner: dark identity ground + "PRO MEMBER" card (level, title, مصاريف / سلسلة / شارات).
 * Free owner: plain theme header. Both: "ضيفه لجروب" (invite via share sheet) + "لينك الدفع" (group mates only),
 * shared groups, badges, ⋯ menu (report / block), and the privacy line. Never shows money, places or friends.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.core.ui.ToastPill
import com.billsplitter.app.feature.profile.domain.model.PublicProfile
import com.billsplitter.app.feature.profile.domain.model.ReportReason
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PublicProfileScreen(
    username: String,
    onNavigateBack: () -> Unit,
    onNavigateToGroup: () -> Unit,
    onNavigateToMyProfile: () -> Unit,
    viewModel: PublicProfileViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val share = koinInject<PlatformShare>()
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    LaunchedEffect(username) { viewModel.onIntent(PublicProfileIntent.Open(username)) }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            PublicProfileUiEffect.Navigation.NavigateBack -> onNavigateBack()
            PublicProfileUiEffect.Navigation.ToGroup -> onNavigateToGroup()
            PublicProfileUiEffect.Navigation.ToMyProfile -> onNavigateToMyProfile()
            is PublicProfileUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is PublicProfileUiEffect.Ui.ShareText -> share.shareText(effect.text)
            is PublicProfileUiEffect.Ui.CopyText -> clipboard.setText(AnnotatedString(effect.text))
        }
    }

    val p = uiState.profile
    val onIntent = viewModel::onIntent
    androidx.compose.runtime.CompositionLocalProvider(LocalProAccent provides p?.takeIf { it.isPro }?.accent) {
    if (p != null && p.isPro) {
        Box(Modifier.fillMaxSize().background(accentGround(p.accent))) {
            Box(Modifier.size(360.dp).offset(140.dp, (-140).dp).clip(CircleShape).background(accentGlow(p.accent)))
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                TopRow(dark = true, onIntent)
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
                    StatRow(publicStats(p))
                }
                Body(p, dark = true, onIntent)
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(24.dp)) { ToastPill(it.visuals.message) }
        }
    } else {
        StepScaffold(
            snackbar = snackbar, title = tr("بروفايل", "Profile"), topBack = { onIntent(PublicProfileIntent.BackClicked) },
            topAction = if (p != null) ({ CircleAction(AppIcon.Info, tr("إبلاغ أو بلوك", "Report or block"), AppColors.Bg3, AppColors.Text) { onIntent(PublicProfileIntent.MenuClicked) } }) else null,
        ) {
            when {
                uiState.isLoading -> LoadingBlock()
                p == null -> EmptyState(
                    emoji = "🔎",
                    title = tr("البروفايل مش متاح", "Profile not available"),
                    detail = uiState.errorMessage ?: tr("يمكن الاسم غلط أو صاحبه خلّاه خاص.", "The username may be wrong, or it's private."),
                )
                else -> {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AvatarImage(p.avatarUrl, p.name, 84.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(p.name, color = AppColors.Text, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text("@${p.username}", color = AppColors.Text2, fontSize = 13.sp)
                    }
                    com.billsplitter.app.core.ui.SplitCard { StatRow(publicStats(p), ink = AppColors.Text, ink2 = AppColors.Text2, line = AppColors.Border) }
                    Body(p, dark = false, onIntent)
                }
            }
        }
    }
    }
    Dialogs(uiState, onIntent)
}

private fun publicStats(p: PublicProfile) = listOf(
    localDigits(p.stats.expenses) to tr("مصروف", "expenses"),
    "${localDigits(p.stats.streak)} 🔥" to tr("سلسلة", "streak"),
    localDigits(p.stats.badgesGot) to tr("شارات", "badges"),
)

@Composable
private fun TopRow(dark: Boolean, onIntent: (PublicProfileIntent) -> Unit) {
    val fill = if (dark) proSurface() else AppColors.Bg3
    val ink = if (dark) AppColors.ProInk else AppColors.Text
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        CircleAction(AppIcon.ChevronLeft, tr("رجوع", "Back"), fill, ink, mirror = true) { onIntent(PublicProfileIntent.BackClicked) }
        Text(tr("بروفايل", "Profile"), Modifier.weight(1f), color = ink, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        CircleAction(AppIcon.Info, tr("إبلاغ أو بلوك", "Report or block"), fill, ink) { onIntent(PublicProfileIntent.MenuClicked) }
    }
}

@Composable
private fun ColumnScope.Body(p: PublicProfile, dark: Boolean, onIntent: (PublicProfileIntent) -> Unit) {
    val ink = if (dark) AppColors.ProInk else AppColors.Text
    val ink2 = if (dark) AppColors.ProInk2 else AppColors.Text2
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("ضيفه لجروب", "Add to a group"), { onIntent(PublicProfileIntent.AddToGroupClicked) }, Modifier.weight(1f), icon = AppIcon.Users)
        if (p.instapay != null) PillButton(tr("لينك الدفع", "Payment link"), { onIntent(PublicProfileIntent.PayLinkClicked) }, Modifier.weight(1f), style = PillStyle.Ghost, icon = AppIcon.Calc)
    }
    if (p.sharedGroups.isNotEmpty()) {
        val shape = RoundedCornerShape(24.dp)
        Column(
            Modifier.fillMaxWidth().clip(shape).background(if (dark) proSurface() else AppColors.Card)
                .border(1.dp, if (dark) proLine() else AppColors.CardBorder, shape).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(tr("جروبات مع بعض", "Groups together"), color = ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            p.sharedGroups.forEach { g ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { onIntent(PublicProfileIntent.SharedGroupClicked(g.id)) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.billsplitter.app.core.ui.GroupIconTile(com.billsplitter.app.core.ui.GroupIcon.of(g.icon), size = 40.dp, iconSize = 20.dp)
                    Column(Modifier.weight(1f)) {
                        Text(g.name, color = ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(tr("${localDigits(g.members)} أعضاء", "${g.members} members"), color = ink2, fontSize = 11.sp)
                    }
                }
            }
        }
    }
    if (p.stats.badges.any { it.got }) {
        Text(tr("شاراته", "Badges"), color = ink, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        BadgesRow(p.stats.badges.filter { it.got }, onDark = dark)
    }
    Text(
        "🔒 " + tr("المبالغ والأماكن والصحاب مش بتظهر لحد", "Amounts, places and friends are never shown"),
        Modifier.fillMaxWidth(), color = ink2, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
    )
}

@Composable
private fun Dialogs(uiState: PublicProfileUiState, onIntent: (PublicProfileIntent) -> Unit) {
    val dismiss = { onIntent(PublicProfileIntent.DialogDismissed) }
    if (uiState.showMenu) SheetDialog(dismiss) {
        PillButton(tr("إبلاغ", "Report"), { onIntent(PublicProfileIntent.ReportClicked) }, Modifier.fillMaxWidth(), style = PillStyle.Ghost)
        PillButton(tr("بلوك", "Block"), { onIntent(PublicProfileIntent.BlockClicked) }, Modifier.fillMaxWidth(), style = PillStyle.Danger)
    }
    if (uiState.showReport) SheetDialog(dismiss, tr("سبب البلاغ", "Why are you reporting?")) {
        listOf(
            ReportReason.Name to tr("اسم أو لقب مسيء", "Offensive name or title"),
            ReportReason.Photo to tr("صورة مش مناسبة", "Inappropriate photo"),
            ReportReason.Spam to tr("سبام أو انتحال شخصية", "Spam or impersonation"),
            ReportReason.Other to tr("حاجة تانية", "Something else"),
        ).forEach { (r, label) -> PillButton(label, { onIntent(PublicProfileIntent.ReportReasonPicked(r)) }, Modifier.fillMaxWidth(), style = PillStyle.Ghost) }
    }
    if (uiState.showBlockConfirm) ConfirmDialog(
        tr("تعمله بلوك؟", "Block this person?"),
        tr("مش هتشوفوا بروفايلات بعض. الجروبات اللي إنتوا فيها مع بعض مش هتتأثر.", "You won't see each other's profiles. Groups you share aren't affected."),
        tr("بلوك", "Block"), { onIntent(PublicProfileIntent.BlockConfirmed) }, dismiss,
    )
    uiState.groupChoices?.takeIf { it.isNotEmpty() }?.let { list ->
        SheetDialog(dismiss, tr("ابعتله دعوة لأنهي جروب؟", "Invite to which group?")) {
            list.forEach { g ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppColors.Bg3).clickable { onIntent(PublicProfileIntent.GroupPicked(g.id, g.name)) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    com.billsplitter.app.core.ui.GroupIconTile(com.billsplitter.app.core.ui.GroupIcon.of(g.icon), size = 40.dp, iconSize = 20.dp)
                    Text(g.name, Modifier.weight(1f), color = AppColors.Text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    AppIconView(AppIcon.Share, size = 16.dp, tint = AppColors.Text2)
                }
            }
            Text(tr("هنعمل لينك دعوة وتبعتهوله — مش هيدخل غير لما يوافق", "We'll make an invite link for you to send — they join only if they accept"), color = AppColors.Text2, fontSize = 12.sp)
        }
    }
}

@Composable
private fun SheetDialog(onDismiss: () -> Unit, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(AppColors.Card).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            title?.let { Text(it, color = AppColors.Text, fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            content()
            TextLink(tr("إلغاء", "Cancel"), onDismiss, Modifier.fillMaxWidth(), color = AppColors.Text2)
        }
    }
}

