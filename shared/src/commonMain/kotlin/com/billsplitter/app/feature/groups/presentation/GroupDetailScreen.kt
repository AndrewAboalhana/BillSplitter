/**
 * GroupDetailScreen — one group (canvas "Split — New Identity" › Group detail / Group manage / Settle up / Invite).
 *
 * Views (GroupDetailUiState.view + inviteCode):
 * 1. Overview: top bar (back circle, group name, invite circle for the owner).
 *    - Forest hero "رصيدك في الجروب": ليك (lime) / عليك (peach) / متسوّي, "من N مصروف · due date",
 *      lime "سوّي الحساب" + outline "فكّر الكل".
 *    - Member strip: initial avatars + name + balance chip (ليه / عليه / متسوّي); tap → Manage.
 *    - "آخر المصروفات": white card, receipt tile, title, "دفع X · date", amount (trash for the creator).
 *    - Bottom row (owner only): lime "صوّر فاتورة" (opens the expense form straight into the scanner) + forest "مصروف".
 * 2. Manage ("أعضاء وإعدادات الجروب"): settle-up date card (caption, "غيّر", quick chips بعد ٣ أيام / بعد أسبوع /
 *    من التقويم / شيل الموعد — owner only); members card (avatar, name, caption, lime "ادعيه" for name-only members,
 *    coral ✕ remove, inline "أضف واحد بالاسم" field + forest plus); actions card (شارك ملخص الجروب, التسويات اللي حصلت,
 *    إلغاء كل لينكات الدعوة, coral اطلع من الجروب).
 * 3. Settle: remaining total, who pays whom cards (InstaPay button when available), record/remind actions.
 * 4. Invite: QR of the invite link (white 200dp tile, forest modules), big code, checks, share link + تمام.
 * Dialogs: due date choice/calendar, leave, remove member, delete expense, confirm settlement.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.groups.presentation

import androidx.compose.foundation.layout.width
import io.github.alexzhirkevich.qrose.options.roundCorners
import io.github.alexzhirkevich.qrose.options.solid
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.size
import com.billsplitter.app.core.i18n.tr
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.core.platform.PlatformApps
import com.billsplitter.app.core.platform.PlatformClipboard
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Avatar
import com.billsplitter.app.core.ui.AppDatePickerDialog
import com.billsplitter.app.core.ui.ChoiceDialog
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.dueCaption
import com.billsplitter.app.core.ui.daysUntil
import com.billsplitter.app.core.ui.nowMs
import com.billsplitter.app.core.ui.DangerButton
import com.billsplitter.app.core.ui.DelButton
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.FeatureRow
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.PersonRow
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.TotalCard
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.clickableNoRipple
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.feature.groups.domain.model.GroupDetail
import com.billsplitter.app.feature.groups.domain.model.GroupExpense
import com.billsplitter.app.feature.groups.domain.model.GroupSettlement
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.groups.domain.model.Transfer
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun GroupDetailScreen(
    onNavigateBack: () -> Unit,
    onNavigateToAddExpense: () -> Unit,
    onNavigateToSettle: (String) -> Unit,
    onNavigateToPro: () -> Unit,
    onNavigateToReceiptStudio: () -> Unit,
    onNavigateToProfile: (String) -> Unit = {},
    /** «ملخص الجروب» switch (Flags.GROUP_SUMMARY). */
    summaryEnabled: Boolean = false,
    /** «بيتنا» tabs (expenses / shopping / bills) under the title; draws nothing while the features are off. */
    homeTabs: @Composable () -> Unit = {},
    onNavigateToSummary: () -> Unit = {},
    viewModel: GroupDetailViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val share = koinInject<PlatformShare>()
    val clipboard = koinInject<PlatformClipboard>()
    val apps = koinInject<PlatformApps>()

    LaunchedEffect(Unit) { viewModel.onIntent(GroupDetailIntent.Refresh) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            is GroupDetailUiEffect.Navigation.ToProfile -> onNavigateToProfile(effect.username)
            GroupDetailUiEffect.Navigation.NavigateBack -> onNavigateBack()
            GroupDetailUiEffect.Navigation.ToAddExpense -> onNavigateToAddExpense()
            GroupDetailUiEffect.Navigation.ToSummary -> onNavigateToSummary()
            is GroupDetailUiEffect.Navigation.ToSettle -> onNavigateToSettle(effect.groupId)
            GroupDetailUiEffect.Navigation.ToPro -> onNavigateToPro()
            GroupDetailUiEffect.Navigation.ToReceiptStudio -> onNavigateToReceiptStudio()
            is GroupDetailUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is GroupDetailUiEffect.Ui.ShareText -> share.shareText(effect.text)
            is GroupDetailUiEffect.Ui.CopyText -> {
                clipboard.copyText(effect.text)
                scope.launch { snackbar.showSnackbar(effect.message) }
                if (effect.openInstapay) apps.openInstapay()
            }
        }
    }

    GroupDetailContent(uiState, snackbar, summaryEnabled, homeTabs, viewModel::onIntent)
}

private fun money(cents: Long, currency: String) = "${cents.formatCents()} ${if (currency == "EGP") tr("ج.م", "EGP") else currency}"

@Composable
private fun CheckLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        com.billsplitter.app.core.ui.AppIconView(AppIcon.Check, size = 18.dp, tint = AppColors.Green)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())
}

/** Settlement due date row. Only the owner can tap it to change the date. */
@Composable
private fun DueDateRow(d: GroupDetail, onIntent: (GroupDetailIntent) -> Unit) {
    val now = nowMs()
    com.billsplitter.app.core.ui.ListRow(
        title = tr("ميعاد التسوية", "Settlement date"),
        caption = d.dueDate?.let { dueCaption(it, now) } ?: if (d.iAmOwner) tr("اضغط عشان تحدد موعد", "Tap to set a date") else tr("صاحب الجروب لسه ماحددش موعد", "The group owner hasn't set a date yet"),
        leading = { com.billsplitter.app.core.ui.IconTile(AppIcon.Clock, AppColors.Mint, AppColors.OnMint, size = 38.dp, iconSize = 18.dp) },
        trailingContent = if (d.iAmOwner) ({ com.billsplitter.app.core.ui.StatusChip(tr("غيّر", "Change"), com.billsplitter.app.core.ui.ChipKind.Lime) }) else null,
        onClick = if (d.iAmOwner) ({ onIntent(GroupDetailIntent.DueDateClicked) }) else null,
    )
}

/** One row of the manage "actions" card: 18dp icon + label, optional colour (coral for leave). */
@Composable
private fun ActionRow(icon: AppIcon, label: String, color: androidx.compose.ui.graphics.Color = AppColors.Text, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        com.billsplitter.app.core.ui.AppIconView(icon, size = 18.dp, tint = color)
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(color = color, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, fontSize = 14.sp))
    }
}

/** Initial avatar with the canvas tint cycle (mint, peach, blue, grey, lime). */
@Composable
private fun InitialAvatar(name: String, index: Int, size: androidx.compose.ui.unit.Dp, photoUrl: String? = null) {
    val tints = listOf(
        AppColors.Mint to AppColors.OnMint, AppColors.Peach to AppColors.OnPeach,
        androidx.compose.ui.graphics.Color(0xFFE6ECF7) to androidx.compose.ui.graphics.Color(0xFF2B4C7E),
        AppColors.Bg3 to AppColors.Text2, AppColors.Action to AppColors.OnAction,
    )
    val (bg, fg) = tints[index % tints.size]
    if (photoUrl != null) { com.billsplitter.app.feature.profile.presentation.AvatarImage(photoUrl, name, size, bg, fg); return }
    Box(Modifier.size(size).clip(androidx.compose.foundation.shape.CircleShape).background(bg), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Text(name.trim().take(1).ifBlank { "؟" }, style = MaterialTheme.typography.titleMedium.copy(color = fg, fontSize = (size.value * 0.4f).sp))
    }
}

private fun colorOf(id: String) = id.hashCode().let { if (it < 0) -it else it }

@Composable
private fun GroupDetailContent(uiState: GroupDetailUiState, snackbar: SnackbarHostState, summaryEnabled: Boolean = false, homeTabs: @Composable () -> Unit = {}, onIntent: (GroupDetailIntent) -> Unit) {
    // Pro lapsed → group is read-only: every owner/write control disappears (server rejects writes anyway: group_read_only).
    val d = uiState.detail?.let { if (it.writable) it else it.copy(iAmOwner = false) }
    val readOnly = uiState.detail?.writable == false
    val me = d?.members?.firstOrNull { it.isMe }
    val settle = d != null && uiState.view == GroupView.Settle && uiState.inviteCode == null
    val myTransfer = uiState.transfers.firstOrNull { it.fromId == me?.id }
    val owedToMe = uiState.transfers.firstOrNull { it.toId == me?.id }
    val owedName = owedToMe?.let { t -> d?.members?.firstOrNull { it.id == t.fromId }?.name }
    val invite = uiState.inviteCode != null && d != null
    val manage = d != null && uiState.view == GroupView.Manage && uiState.inviteCode == null

    when {
        invite -> StepScaffold(
            snackbar = snackbar, title = tr("ادعي أعضاء", "Invite members"),
            bottomLabel = tr("شارك اللينك", "Share link"), onBottomClick = { onIntent(GroupDetailIntent.ShareInviteClicked) },
            secondaryLabel = tr("تمام", "Done"), onBack = { onIntent(GroupDetailIntent.CloseInviteClicked) }, secondaryBeside = true,
            topBack = { onIntent(GroupDetailIntent.CloseInviteClicked) },
        ) {
            // QR of the invite link in a white 200dp tile (forest modules, rounded), then the code.
            val qr = io.github.alexzhirkevich.qrose.rememberQrCodePainter(
                data = InviteLinks.webLink(uiState.inviteCode.orEmpty()),
                shapes = io.github.alexzhirkevich.qrose.options.QrShapes(
                    darkPixel = io.github.alexzhirkevich.qrose.options.QrPixelShape.roundCorners(),
                    ball = io.github.alexzhirkevich.qrose.options.QrBallShape.roundCorners(.25f),
                    frame = io.github.alexzhirkevich.qrose.options.QrFrameShape.roundCorners(.25f),
                ),
                colors = io.github.alexzhirkevich.qrose.options.QrColors(
                    dark = io.github.alexzhirkevich.qrose.options.QrBrush.solid(AppColors.Hero),
                ),
            )
            Box(
                Modifier.fillMaxWidth().padding(top = 16.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                Box(Modifier.size(200.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(32.dp)).background(androidx.compose.ui.graphics.Color.White).padding(20.dp)) {
                    androidx.compose.foundation.Image(qr, contentDescription = tr("كود QR للدعوة", "Invite QR code"), modifier = Modifier.fillMaxSize())
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (uiState.inviteForName != null) Text(tr("الكود ده مخصوص لـ ${uiState.inviteForName}", "This code is reserved for ${uiState.inviteForName}"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnMint))
                Text(tr("كود الجروب", "Group code"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
                Text(InviteLinks.display(uiState.inviteCode.orEmpty()), style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = 4.sp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CheckLine(tr("بيفتح التطبيق على طول", "Opens the app directly"))
                CheckLine(tr("بيتزامن تلقائي وكل واحد يشوف رصيده", "Syncs automatically; everyone sees their balance"))
                CheckLine(
                    if (uiState.inviteForName != null) tr("بيشتغل مرة واحدة ويربط صاحبه بالاسم ده وبكل مصاريفه", "Works once and links its owner to this name and all their expenses")
                    else tr("صالح ٧ أيام ولحد ٢٠ شخص", "Valid for 7 days and up to 20 people"),
                )
            }
        }
        settle -> StepScaffold(
            snackbar = snackbar, title = tr("سوّي الحساب", "Settle up"),
            topBack = { onIntent(GroupDetailIntent.SettleClosed) },
        ) {
            val d = d!!
            val total = uiState.transfers.sumOf { it.amountCents }
            // Forest hero: what's left + how many transfers.
            Column(
                Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)).background(AppColors.Hero).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(tr("الباقي في الجروب", "Left in the group"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
                Text(money(total, d.currency), style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero, fontSize = 30.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                Text(tr("${uiState.transfers.size} تحويلات بس علشان الكل يبقى متسوّي", "Only ${uiState.transfers.size} transfers to settle everyone"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f)))
            }
            if (uiState.actionError != null) com.billsplitter.app.core.ui.InfoStrip(uiState.actionError, com.billsplitter.app.core.ui.StripKind.Error)
            val overdue = d.dueDate?.let { (daysUntil(it, nowMs()) ?: 0) < 0 } == true
            if (overdue && uiState.transfers.isNotEmpty()) com.billsplitter.app.core.ui.InfoStrip(tr("عدّى موعد التسوية. ادفعوا اللي عليكم وسجّلوه هنا.", "The settlement date has passed. Pay what you owe and record it here."), com.billsplitter.app.core.ui.StripKind.Warning)
            Text(tr("مين يدفع لمين", "Who pays whom"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp))
            if (uiState.transfers.isEmpty()) {
                com.billsplitter.app.core.ui.InfoStrip(tr("كله متسوّي، محدش عليه حاجة لحد.", "All settled, nobody owes anything."), com.billsplitter.app.core.ui.StripKind.Success, icon = AppIcon.Check)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    uiState.transfers.forEach { t ->
                        val from = d.members.firstOrNull { it.id == t.fromId }
                        val to = d.members.firstOrNull { it.id == t.toId }
                        val title = when {
                            from?.isMe == true -> tr("انت تدفع لـ${to?.name.orEmpty()}", "You pay ${to?.name.orEmpty()}")
                            to?.isMe == true -> tr("${from?.name.orEmpty()} بيدفعلك", "${from?.name.orEmpty()} pays you")
                            else -> tr("${from?.name.orEmpty()} يدفع لـ${to?.name.orEmpty()}", "${from?.name.orEmpty()} pays ${to?.name.orEmpty()}")
                        }
                        val toMe = to?.isMe == true
                        val shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)
                        // White card; the one paying me gets a forest border + "اتدفع" / "فكّره".
                        Column(
                            Modifier.fillMaxWidth().clip(shape).background(AppColors.Card)
                                .border(androidx.compose.foundation.BorderStroke(2.dp, if (toMe) AppColors.Hero else androidx.compose.ui.graphics.Color.Transparent), shape)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                com.billsplitter.app.feature.profile.presentation.AvatarImage(from?.avatarUrl, from?.name.orEmpty(), 40.dp, AppColors.Peach, AppColors.OnPeach)
                                com.billsplitter.app.core.ui.AppIconView(AppIcon.ChevronLeft, size = 18.dp, tint = AppColors.Text2)
                                com.billsplitter.app.feature.profile.presentation.AvatarImage(to?.avatarUrl, to?.name.orEmpty(), 40.dp, AppColors.Mint, AppColors.OnMint)
                                Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), modifier = Modifier.weight(1f))
                                Text(t.amountCents.formatCents(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
                            }
                            if (toMe || d.iAmOwner) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Only the owner records payments (server rule); anyone owed can send a reminder.
                                if (d.iAmOwner) com.billsplitter.app.core.ui.PillButton(tr("اتدفع", "Paid"), { onIntent(GroupDetailIntent.SettleClicked(t)) }, Modifier.weight(1f).height(44.dp))
                                if (toMe) com.billsplitter.app.core.ui.PillButton(tr("فكّره", "Remind"), { onIntent(GroupDetailIntent.ReminderClicked(t)) }, Modifier.weight(1f).height(44.dp), style = com.billsplitter.app.core.ui.PillStyle.Ghost)
                            }
                        }
                    }
                }
                // Not the owner: tell the other person and let them confirm (all-groups screen).
                if (!d.iAmOwner && (myTransfer != null || owedToMe != null)) com.billsplitter.app.core.ui.PillButton(
                    if (myTransfer != null) tr("بلّغ إني دفعت", "I paid, let them know") else tr("وصلني", "Got it"),
                    { onIntent(GroupDetailIntent.TellPaidClicked) }, Modifier.fillMaxWidth(), icon = if (myTransfer != null) AppIcon.Bell else AppIcon.Check,
                )
                // InstaPay row for my own transfer when the receiver saved an address.
                val payTo = myTransfer?.let { t -> d.members.firstOrNull { it.id == t.toId } }
                if (myTransfer != null && payTo?.instapayAddress != null) {
                    com.billsplitter.app.core.ui.SplitCard(modifier = Modifier.clickable { onIntent(GroupDetailIntent.InstapayClicked(myTransfer)) }, padding = 14.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            com.billsplitter.app.core.ui.IconTile(AppIcon.Calc, androidx.compose.ui.graphics.Color(0xFFE6ECF7), androidx.compose.ui.graphics.Color(0xFF2B4C7E), size = 40.dp, iconSize = 20.dp)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tr("ادفع بإنستاباي", "Pay with InstaPay"), style = MaterialTheme.typography.titleSmall)
                                Text(tr("عنوان ${payTo.name}: ${payTo.instapayAddress}", "${payTo.name}'s address: ${payTo.instapayAddress}"), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                Text(
                    if (d.iAmOwner) tr("الدفع بيتم برا التطبيق. سجّله هنا بعد ما تتأكد إنه اتدفع.", "Payment happens outside the app. Record it here once you've confirmed it was paid.") else tr("الدفع بيتم برا التطبيق. الحساب بيتقفل لما اللي ليه الفلوس يأكد إنها وصلت.", "Payment happens outside the app. The debt closes once the person who is owed confirms."),
                    style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2), textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        manage -> StepScaffold(
            snackbar = snackbar, title = tr("أعضاء وإعدادات الجروب", "Group members & settings"),
            topBack = { onIntent(GroupDetailIntent.ManageClosed) },
        ) {
            val d = d!!
            if (uiState.actionError != null) com.billsplitter.app.core.ui.InfoStrip(uiState.actionError, com.billsplitter.app.core.ui.StripKind.Error)
            // 1. Settle-up date card: title + caption, owner gets "غيّر" and the quick chips.
            com.billsplitter.app.core.ui.SplitCard(gap = 10.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(tr("ميعاد التسوية", "Settle-up date"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                        Text(
                            d.dueDate?.let { dueCaption(it, nowMs()) } ?: if (d.iAmOwner) tr("لسه متحددش", "Not set yet") else tr("صاحب الجروب لسه ماحددش موعد", "The owner hasn't set a date yet"),
                            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2),
                        )
                    }
                    if (d.iAmOwner) com.billsplitter.app.core.ui.StatusChip(tr("غيّر", "Change"), com.billsplitter.app.core.ui.ChipKind.Lime, Modifier.clickable { onIntent(GroupDetailIntent.DueDateClicked) })
                }
                if (d.iAmOwner) Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.billsplitter.app.core.ui.StatusChip(tr("بعد ٣ أيام", "In 3 days"), com.billsplitter.app.core.ui.ChipKind.Neutral, Modifier.clickable { onIntent(GroupDetailIntent.DueDatePicked(3)) })
                    com.billsplitter.app.core.ui.StatusChip(tr("بعد أسبوع", "In a week"), com.billsplitter.app.core.ui.ChipKind.Neutral, Modifier.clickable { onIntent(GroupDetailIntent.DueDatePicked(7)) })
                    com.billsplitter.app.core.ui.StatusChip(tr("من التقويم", "From calendar"), com.billsplitter.app.core.ui.ChipKind.Neutral, Modifier.clickable { onIntent(GroupDetailIntent.DueDateClicked); onIntent(GroupDetailIntent.DueCalendarClicked) })
                    if (d.dueDate != null) com.billsplitter.app.core.ui.StatusChip(tr("شيل الموعد", "Remove date"), com.billsplitter.app.core.ui.ChipKind.Owe, Modifier.clickable { onIntent(GroupDetailIntent.DueDatePicked(null)) })
                }
            }
            // 2. Members card + inline "أضف واحد بالاسم" row.
            com.billsplitter.app.core.ui.SplitCard(gap = 0.dp, padding = 16.dp) {
                d.members.forEachIndexed { i, m ->
                    if (i > 0) com.billsplitter.app.core.ui.RowDivider()
                    val balance = when {
                        m.balanceCents > 0 -> tr("ليه ${m.balanceCents.formatCents()}", "Owed ${m.balanceCents.formatCents()}")
                        m.balanceCents < 0 -> tr("عليه ${(-m.balanceCents).formatCents()}", "Owes ${(-m.balanceCents).formatCents()}")
                        else -> tr("متسوّي", "Settled")
                    }
                    val caption = when {
                        m.isGhost -> tr("اسم بس · $balance", "Name only · $balance") + if (d.iAmOwner) tr(" · دوس للدعوة", " · tap to invite") else ""
                        m.isOwner -> tr("$balance · صاحب الجروب", "$balance · group owner")
                        else -> balance
                    }
                    // Members with a public @username open their profile on tap.
                    val profileTap = m.username?.takeIf { !m.isMe }
                    Row(
                        Modifier.fillMaxWidth().then(if (profileTap != null) Modifier.clickable { onIntent(GroupDetailIntent.MemberProfileClicked(profileTap)) } else Modifier).padding(vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        InitialAvatar(m.name, i, 38.dp, m.avatarUrl)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(m.name + if (m.isMe) tr(" (انت)", " (you)") else "", style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
                            Text(listOfNotNull(m.username?.let { "\u2066@$it\u2069" }, caption).joinToString(" · "), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
                        }
                        if (d.iAmOwner && m.isGhost) {
                            Row(
                                Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp)).background(AppColors.Action)
                                    .clickable { onIntent(GroupDetailIntent.InviteForMemberClicked(m.id)) }.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                com.billsplitter.app.core.ui.AppIconView(AppIcon.Users, size = 14.dp, tint = AppColors.OnAction)
                                Text(tr("ادعيه", "Invite"), style = MaterialTheme.typography.labelSmall.copy(color = AppColors.OnAction, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 12.sp))
                            }
                        }
                        if (d.iAmOwner && !m.isMe) Box(
                            Modifier.size(40.dp).clip(androidx.compose.foundation.shape.CircleShape).clickable(onClickLabel = tr("شيل من الجروب", "Remove from the group")) { onIntent(GroupDetailIntent.RemoveMemberClicked(m.id)) },
                            contentAlignment = androidx.compose.ui.Alignment.Center,
                        ) { com.billsplitter.app.core.ui.AppIconView(AppIcon.Close, size = 16.dp, tint = AppColors.OnPeach) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AppField(uiState.ghostName, { onIntent(GroupDetailIntent.GhostNameChanged(it)) }, tr("أضف واحد بالاسم", "Add someone by name"), Modifier.weight(1f))
                    Box(
                        Modifier.size(44.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(AppColors.Hero)
                            .clickable(enabled = uiState.ghostName.isNotBlank() && !uiState.isBusy) { onIntent(GroupDetailIntent.GhostConfirmed) },
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) { com.billsplitter.app.core.ui.AppIconView(AppIcon.Plus, size = 20.dp, tint = AppColors.Action) }
                }
            }
            // 3. Actions card: share summary, settlements (expand), revoke links (owner), leave (coral).
            var showSettlements by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            com.billsplitter.app.core.ui.SplitCard(gap = 0.dp, padding = 16.dp) {
                ActionRow(AppIcon.Share, tr("شارك ملخص الجروب", "Share group summary")) { onIntent(GroupDetailIntent.ShareSummaryClicked) }
                if (d.settlements.isNotEmpty()) {
                    ActionRow(AppIcon.Check, tr("التسويات اللي حصلت (${d.settlements.size})", "Settlements made (${d.settlements.size})")) { showSettlements = !showSettlements }
                    if (showSettlements) d.settlements.forEach { st ->
                        com.billsplitter.app.core.ui.ListRow(title = "${st.fromName} ← ${st.toName}", caption = st.date, trailing = st.amountCents.formatCents())
                    }
                }
                if (d.iAmOwner) ActionRow(AppIcon.Close, tr("إلغاء كل لينكات الدعوة", "Revoke all invite links")) { onIntent(GroupDetailIntent.RevokeInvitesClicked) }
                ActionRow(AppIcon.ChevronLeft, tr("اطلع من الجروب", "Leave the group"), AppColors.OnPeach) { onIntent(GroupDetailIntent.LeaveClicked) }
            }
        }
        else -> StepScaffold(
            snackbar = snackbar,
            title = d?.name,
            topBack = { onIntent(GroupDetailIntent.BackClicked) },
            topAction = if (d?.iAmOwner == true) ({
                Box(
                    Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape).background(AppColors.Card).clickable { onIntent(GroupDetailIntent.InviteClicked) },
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) { com.billsplitter.app.core.ui.AppIconView(AppIcon.Users, size = 20.dp) }
            }) else null,
            bottomBar = if (d?.writable == true) ({
    // Pinned bottom actions (any member can add expenses): lime "صوّر فاتورة" + forest "مصروف".
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                com.billsplitter.app.core.ui.PillButton(tr("صوّر فاتورة", "Scan receipt"), { onIntent(GroupDetailIntent.ScanClicked) }, Modifier.weight(1f), icon = AppIcon.Camera)
                Row(
                    Modifier.weight(1f).height(54.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp)).background(AppColors.Hero)
                        .clickable(enabled = !uiState.isBusy) { onIntent(GroupDetailIntent.AddExpenseClicked) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    com.billsplitter.app.core.ui.AppIconView(AppIcon.Plus, size = 18.dp, tint = AppColors.OnHero)
                    Text(" " + tr("مصروف", "Expense"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.OnHero, fontSize = 16.sp))
                }
            }
            }) else null,
        ) {
            when {
                d == null && uiState.isLoading -> com.billsplitter.app.core.ui.GroupDetailSkeleton()
                d == null -> {
                    EmptyState(AppIcon.WifiOff, tr("مش قادر أفتح الجروب", "Can't open the group"), uiState.errorMessage ?: tr("حصل خطأ", "Something went wrong"))
                    SoftButton(tr("جرّب تاني", "Try again"), { onIntent(GroupDetailIntent.RetryClicked) }, Modifier.fillMaxWidth())
                }
                else -> {
                    val bal = me?.balanceCents ?: 0L
                    homeTabs()
                    com.billsplitter.app.core.ui.HeroCard {
                        Text(tr("رصيدك في الجروب", "Your balance in the group"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f)))
                        Text(
                            when { bal > 0 -> tr("ليك ${money(bal, d.currency)}", "You're owed ${money(bal, d.currency)}"); bal < 0 -> tr("عليك ${money(-bal, d.currency)}", "You owe ${money(-bal, d.currency)}"); else -> tr("متسوّي", "Settled") },
                            style = MaterialTheme.typography.headlineMedium.copy(color = if (bal > 0) AppColors.Action else if (bal < 0) androidx.compose.ui.graphics.Color(0xFFFFB59F) else AppColors.OnHero, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        )
                        Text(
                            tr("من ${d.expenses.size} مصروف", "From ${d.expenses.size} expenses") + (d.dueDate?.let { " · " + dueCaption(it, nowMs()) } ?: ""),
                            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.75f)),
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            com.billsplitter.app.core.ui.PillButton(tr("سوّي الحساب", "Settle up"), { onIntent(GroupDetailIntent.SettleOpened) }, Modifier.weight(1f))
                            if (uiState.transfers.isNotEmpty()) {
                                Box(
                                    Modifier.weight(1f).height(54.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                                        .border(androidx.compose.foundation.BorderStroke(1.5.dp, AppColors.OnHero.copy(alpha = 0.35f)), androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                                        .clickable { onIntent(GroupDetailIntent.RemindAllClicked) },
                                    contentAlignment = androidx.compose.ui.Alignment.Center,
                                ) { Text(tr("فكّر الكل", "Remind all"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.OnHero)) }
                            }
                        }
                    }
                    val overdue = d.dueDate?.let { (daysUntil(it, nowMs()) ?: 0) < 0 } == true
                    if (overdue && uiState.transfers.isNotEmpty()) com.billsplitter.app.core.ui.InfoStrip(tr("عدّى موعد التسوية. افتح سوّي الحساب وادفع اللي عليك.", "The settlement date has passed. Open Settle up and pay what you owe."), com.billsplitter.app.core.ui.StripKind.Warning)
                    if (uiState.actionError != null) com.billsplitter.app.core.ui.InfoStrip(uiState.actionError, com.billsplitter.app.core.ui.StripKind.Error)
                    if (uiState.errorMessage != null) com.billsplitter.app.core.ui.InfoStrip(uiState.errorMessage, com.billsplitter.app.core.ui.StripKind.Error)
                    if (readOnly) ReadOnlyCard { onIntent(GroupDetailIntent.UpgradeClicked) }

                    // Member strip: initial avatar, name, balance chip. Tap → members & settings.
                    Row(
                        Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).clickable { onIntent(GroupDetailIntent.ManageOpened) }
                            .horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = if (d.members.size <= 4) Arrangement.SpaceAround else Arrangement.spacedBy(14.dp),
                    ) {
                        d.members.forEachIndexed { mi, m ->
                            // Fixed 84dp column: long names ellipsize, amount on its own line, so nothing overlaps or gets cut.
                            Column(Modifier.width(84.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                InitialAvatar(m.name, mi, 48.dp, m.avatarUrl)
                                Text(
                                    if (m.isMe) tr("أنت", "You") else m.name,
                                    style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                                    maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                                val (label, color) = when {
                                    m.balanceCents > 0 -> tr("ليه ${m.balanceCents.formatCents()}", "+${m.balanceCents.formatCents()}") to AppColors.OnMint
                                    m.balanceCents < 0 -> tr("عليه ${(-m.balanceCents).formatCents()}", "−${(-m.balanceCents).formatCents()}") to AppColors.OnPeach
                                    else -> tr("متسوّي", "Settled") to AppColors.Text2
                                }
                                Text(label, style = MaterialTheme.typography.labelSmall.copy(color = color, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 11.sp), maxLines = 1)
                            }
                        }
                    }

                    if (summaryEnabled && d.expenses.isNotEmpty()) com.billsplitter.app.core.ui.SplitCard(padding = 8.dp) {
                        com.billsplitter.app.core.ui.SettingsRow(AppIcon.Calc, tr("ملخص الجروب", "Group summary"), tr("كل واحد دفع كام وعلى إيه", "Who paid how much, and for what"), com.billsplitter.app.core.ui.LocalFeatureTag.current(com.billsplitter.app.feature.update.domain.model.Flags.GROUP_SUMMARY)) { onIntent(GroupDetailIntent.SummaryClicked) }
                    }

                    // Header + "شارك كفاتورة" chip → Receipt Studio with the group's expenses (everyone can share).
                    Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(tr("آخر المصروفات", "Recent expenses"), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp), modifier = Modifier.weight(1f))
                        if (d.expenses.isNotEmpty()) Row(
                            Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp)).background(AppColors.Hero)
                                .clickable { onIntent(GroupDetailIntent.ShareReceiptClicked) }.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            com.billsplitter.app.core.ui.AppIconView(AppIcon.Receipt, size = 15.dp, tint = AppColors.Action)
                            Text(tr("شارك كفاتورة", "Share as receipt"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Action, fontSize = 12.sp))
                        }
                    }
                    if (d.expenses.isEmpty()) {
                        com.billsplitter.app.core.ui.InfoStrip(
                            tr("لسه مفيش مصروفات. دوس «مصروف» أو «صوّر فاتورة» تحت.", "No expenses yet. Tap «Expense» or «Scan receipt» below."),
                            com.billsplitter.app.core.ui.StripKind.Info,
                        )
                    } else {
                        com.billsplitter.app.core.ui.SplitCard(gap = 0.dp) {
                            var expanded by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }
                            d.expenses.forEachIndexed { i, e ->
                                if (i > 0) com.billsplitter.app.core.ui.RowDivider()
                                Column(Modifier.fillMaxWidth().clickable { expanded = if (expanded == e.id) null else e.id }) {
                                com.billsplitter.app.core.ui.ListRow(
                                    title = e.title, caption = tr("دفع ${e.paidByName}", "Paid by ${e.paidByName}") + (e.addedByName?.let { tr(" · ضافه $it", " · added by $it") } ?: "") + if (e.date.isNotBlank()) " · " + e.date.take(10) else "",
                                    leading = { com.billsplitter.app.core.ui.IconTile(AppIcon.Receipt, AppColors.Bg3, AppColors.Text2, size = 42.dp, iconSize = 20.dp) },
                                    trailing = e.amountCents.formatCents(),
                                    trailingContent = if (e.canDelete) ({ DelButton { onIntent(GroupDetailIntent.DeleteExpenseClicked(e.id)) } }) else null,
                                )
                                androidx.compose.animation.AnimatedVisibility(expanded == e.id) { ExpenseDetails(e) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showDueDialog && d != null) {
        val dismiss = { onIntent(GroupDetailIntent.DialogDismissed) }
        when {
            uiState.dueCalendar -> AppDatePickerDialog({ onIntent(GroupDetailIntent.DueCalendarPicked(it)) }, dismiss)
            else -> {
                val options = buildList {
                    add(tr("بعد 3 أيام", "In 3 days") to { onIntent(GroupDetailIntent.DueDatePicked(3)) })
                    add(tr("بعد أسبوع", "In a week") to { onIntent(GroupDetailIntent.DueDatePicked(7)) })
                    add(tr("اختار يوم من التقويم", "Pick a day from the calendar") to { onIntent(GroupDetailIntent.DueCalendarClicked) })
                    if (d.dueDate != null) add(tr("شيل الموعد", "Remove the date") to { onIntent(GroupDetailIntent.DueDatePicked(null)) })
                }
                ChoiceDialog(tr("موعد التسوية", "Settlement date"), options, dismiss, dangerLast = d.dueDate != null)
            }
        }
    }
    if (uiState.confirmLeave) ConfirmDialog(
        tr("تطلع من الجروب؟", "Leave the group?"), tr("مصاريفك هتفضل ظاهرة لأصحابك باسمك عشان الحسابات تفضل مظبوطة.", "Your expenses stay visible to your friends under your name so the balances stay correct."), tr("اطلع", "Leave"),
        { onIntent(GroupDetailIntent.LeaveConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
    )
    if (uiState.confirmRemoveMemberId != null) ConfirmDialog(
        tr("تشيل العضو ده؟", "Remove this member?"), if (d?.members?.firstOrNull { it.id == uiState.confirmRemoveMemberId }?.balanceCents == 0L) tr("هيتشال من الجروب، واسمه هيفضل على المصاريف القديمة بس.", "They leave the group. Their name stays only on past expenses.")
        else tr("حسابه لسه مفتوح، فاسمه هيفضل في الجروب لحد ما يتسوّى.", "Their balance is still open, so the name stays in the group until it's settled."), tr("شيله", "Remove"),
        { onIntent(GroupDetailIntent.RemoveMemberConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
    )
    val blocked = uiState.removeBlockedId?.let { id -> d?.members?.firstOrNull { it.id == id } }
    if (blocked != null && d != null) ConfirmDialog(
        tr("حساب ${blocked.name} لسه مفتوح", "${blocked.name} isn't settled yet"),
        if (blocked.balanceCents > 0) tr("ليه ${money(blocked.balanceCents, d.currency)}. سوّيها الأول وبعدها تقدر تشيله.", "They're owed ${money(blocked.balanceCents, d.currency)}. Settle it first, then you can remove them.")
        else tr("عليه ${money(-blocked.balanceCents, d.currency)}. سوّيها الأول وبعدها تقدر تشيله.", "They owe ${money(-blocked.balanceCents, d.currency)}. Settle it first, then you can remove them."),
        tr("سوّي الحساب", "Settle up"), { onIntent(GroupDetailIntent.SettleOpened) }, { onIntent(GroupDetailIntent.DialogDismissed) },
    )
    if (uiState.confirmDeleteExpenseId != null) ConfirmDialog(
        tr("تمسح المصروف؟", "Delete the expense?"), tr("هيتعدّل حساب كل الأعضاء.", "Everyone's balance will be recalculated."), tr("امسح", "Delete"),
        { onIntent(GroupDetailIntent.DeleteExpenseConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
    )
    val pending = uiState.confirmSettle
    if (pending != null && d != null) {
        val from = d.members.firstOrNull { it.id == pending.fromId }?.name.orEmpty()
        val to = d.members.firstOrNull { it.id == pending.toId }?.name.orEmpty()
        ConfirmDialog(
            tr("تسجّل التسوية؟", "Record the settlement?"), tr("$from دفع ${money(pending.amountCents, d.currency)} لـ $to.", "$from paid ${money(pending.amountCents, d.currency)} to $to."), tr("تمام، اتدفع", "Yes, it's paid"),
            { onIntent(GroupDetailIntent.SettleConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) },
        )
    }
}

@Composable
private fun GhostCard(uiState: GroupDetailUiState, onIntent: (GroupDetailIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(tr("ضيف حد بالاسم", "Add someone by name"), style = MaterialTheme.typography.titleLarge)
            Text(tr("مفيد لو صاحبك لسه معندوش حساب. تقدر تبعتله دعوة بعدين وياخد نفس الاسم بكل مصاريفه.", "Handy when your friend doesn't have an account yet. You can send them an invite later and they'll take the same name with all their expenses."), style = MaterialTheme.typography.bodySmall)
            LabeledField(tr("الاسم", "Name")) { AppField(uiState.ghostName, { onIntent(GroupDetailIntent.GhostNameChanged(it)) }, tr("اسمه", "Their name"), Modifier.fillMaxWidth()) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftButton(tr("إلغاء", "Cancel"), { onIntent(GroupDetailIntent.GhostCancelled) }, Modifier.weight(1f))
                GoldButton(tr("إضافة", "Add"), { onIntent(GroupDetailIntent.GhostConfirmed) }, Modifier.weight(1f), enabled = !uiState.isBusy)
            }
        }
    }
}

@Preview
@Composable
private fun GroupDetailPreview() {
    val members = listOf(
        Member("a", "Andrew", isGhost = false, isMe = true, isOwner = true, balanceCents = 6666),
        Member("b", "Mina", isGhost = true, isMe = false, isOwner = false, balanceCents = -3333),
        Member("c", "Sara", isGhost = false, isMe = false, isOwner = false, balanceCents = -3333),
    )
    val detail = GroupDetail(
        "g", tr("رحلة الساحل", "Beach trip"), "EGP", members,
        listOf(GroupExpense("e", tr("عشا", "Dinner"), 10000, "a", "Andrew", "2026-12-04", canDelete = true)),
        emptyList(), "a", iAmOwner = true,
    )
    AppTheme {
        GroupDetailContent(
            GroupDetailUiState(detail = detail, transfers = listOf(Transfer("b", "a", 3333), Transfer("c", "a", 3333))),
            remember { SnackbarHostState() },
        ) {}
    }
}

/** Canvas "Pro Status — lapsed" strip for a group: lock note + lime "جدّد Pro". Data stays; only writes are blocked. */
@Composable
private fun ReadOnlyCard(onUpgrade: () -> Unit) {
    com.billsplitter.app.core.ui.SplitCard {
        com.billsplitter.app.core.ui.InfoStrip(
            tr("الجروب ده للقراءة بس. اشتراك Pro خلص، فمش هتقدر تضيف أو تعدّل أو تسوّي. كل بياناتك محفوظة.", "This group is read-only. Your Pro subscription ended, so you can't add, edit or settle. All your data is safe."),
            com.billsplitter.app.core.ui.StripKind.Warning,
        )
        com.billsplitter.app.core.ui.PillButton(tr("جدّد Pro", "Renew Pro"), onUpgrade, Modifier.fillMaxWidth())
    }
}

/** Expanded breakdown of one expense: who paid what, each person's share, and who added it. */
@Composable
private fun ExpenseDetails(e: com.billsplitter.app.feature.groups.domain.model.GroupExpense) {
    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(AppColors.Bg3).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        @Composable fun line(name: String, cents: Long) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium)
            Text(cents.formatCents(), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        }
        Text(tr("دفع", "Paid"), style = MaterialTheme.typography.labelMedium.copy(color = AppColors.Text2))
        e.payers.forEach { (n, c) -> line(n, c) }
        if (e.shares.isNotEmpty()) {
            Text(tr("نصيب كل واحد", "Each share"), style = MaterialTheme.typography.labelMedium.copy(color = AppColors.Text2))
            e.shares.forEach { (n, c) -> line(n, c) }
        }
        e.addedByName?.let { Text(tr("ضافه $it", "Added by $it"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text3)) }
    }
}
