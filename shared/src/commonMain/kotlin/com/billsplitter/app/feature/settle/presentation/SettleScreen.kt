/**
 * SettleScreen — "Settle up" for all groups (canvas "Split — New Identity" › Groups › SettleAll*, SettleConfirm, SettlePaidSheet).
 *
 * One card per group with something open. Ring colours follow the group's member strip: coral = this person owes,
 * teal = this person is owed; the caption says the same in words. The app never moves money, it only records it.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.settle.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.platform.PlatformClipboard
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.GroupIcon
import com.billsplitter.app.core.ui.GroupIconTile
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SkeletonBox
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.StripKind
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.core.ui.formatCents
import com.billsplitter.app.feature.groups.domain.model.Member
import com.billsplitter.app.feature.profile.presentation.AvatarImage
import com.billsplitter.app.feature.settle.domain.model.SettleKind
import com.billsplitter.app.feature.settle.domain.model.SettleLine
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SettleScreen(onNavigateBack: () -> Unit, viewModel: SettleViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = koinInject<PlatformClipboard>()
    val share = koinInject<PlatformShare>()
    val uri = LocalUriHandler.current
    // Also after coming back from the bank app or WhatsApp: the other person may have answered meanwhile.
    LifecycleResumeEffect(Unit) { viewModel.onIntent(SettleIntent.Refresh); onPauseOrDispose { } }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            SettleUiEffect.Navigation.NavigateBack -> onNavigateBack()
            is SettleUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is SettleUiEffect.Ui.CopyText -> { clipboard.copyText(effect.text); scope.launch { snackbar.showSnackbar(effect.message) } }
            is SettleUiEffect.Ui.OpenWhatsApp ->
                runCatching { uri.openUri("https://wa.me/?text=" + effect.text.encodeURLParameter()) }.onFailure { share.shareText(effect.text) }
        }
    }
    SettleContent(uiState, snackbar, viewModel::onIntent)
}

/** "100" or "33.33": whole amounts drop the decimals. */
private fun Long.short(): String = formatCents().removeSuffix(".00")
private fun currency(code: String) = if (code == "EGP") tr("ج.م", "EGP") else code
private val SettleLine.cash: String get() = "${amountCents.short()} ${currency(currency)}"

@Composable
internal fun SettleContent(uiState: SettleUiState, snackbar: SnackbarHostState, onIntent: (SettleIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = tr("سوّي الحساب", "Settle up"), topBack = { onIntent(SettleIntent.BackClicked) }) {
        when {
            uiState.isLoading -> Skeleton()
            uiState.errorMessage != null -> {
                InfoStrip(uiState.errorMessage, StripKind.Error)
                PillButton(tr("جرّب تاني", "Try again"), { onIntent(SettleIntent.RetryClicked) }, Modifier.fillMaxWidth(), style = PillStyle.Ghost)
            }
            uiState.cards.isEmpty() -> AllSettled()
            else -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat(tr("ليك", "You are owed"), uiState.owedCents, AppColors.Green, Modifier.weight(1f))
                    Stat(tr("عليك", "You owe"), uiState.oweCents, AppColors.Red, Modifier.weight(1f))
                }
                uiState.cards.forEach { GroupCard(it, uiState.busyKey, onIntent) }
                if (uiState.settledNames.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.Text2)
                    Text(tr("متسوّي: ", "Settled: ") + uiState.settledNames.joinToString(tr("، ", ", ")), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    Dialogs(uiState, onIntent)
}

@Composable
private fun Stat(label: String, cents: Long, color: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier.clip(shape).background(AppColors.Card).border(1.dp, AppColors.CardBorder, shape).padding(horizontal = 16.dp, vertical = 11.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
        Text(cents.short(), style = MaterialTheme.typography.titleLarge.copy(color = if (cents == 0L) AppColors.Text else color, fontSize = 20.sp, fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun GroupCard(card: SettleCard, busyKey: String?, onIntent: (SettleIntent) -> Unit) {
    SplitCard(gap = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GroupIconTile(GroupIcon.of(card.icon), size = 36.dp, iconSize = 19.dp)
            Text(card.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            val b = card.myBalanceCents
            if (b != 0L) Text(if (b > 0) tr("ليك ${b.short()}", "You get ${b.short()}") else tr("عليك ${(-b).short()}", "You owe ${(-b).short()}"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
        }
        card.lines.forEachIndexed { i, line ->
            if (i > 0) RowDivider()
            PersonLine(line, enabled = busyKey == null, onIntent)
        }
    }
}

@Composable
private fun PersonLine(line: SettleLine, enabled: Boolean, onIntent: (SettleIntent) -> Unit) {
    val owesMe = line.kind == SettleKind.Owed || line.kind == SettleKind.Answer
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RingAvatar(line.person, 42.dp, if (owesMe) AppColors.Red else AppColors.Green)
            Column(Modifier.weight(1f)) {
                val caption = when (line.kind) {
                    SettleKind.Pay, SettleKind.PayWaiting -> tr("ادفع لـ", "Pay")
                    SettleKind.Owed -> tr("ليك عند", "Owes you")
                    SettleKind.Answer -> tr("دفعة من", "Payment from")
                }
                Text(caption, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
                Text(line.person.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                val note = when {
                    line.kind == SettleKind.Answer -> tr("وصلتك؟", "Did you get it?")
                    line.person.isGhost -> tr("من غير حساب", "No account")
                    else -> null
                }
                if (note != null) Text(note, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(line.amountCents.short(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold))
                Text(currency(line.currency), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp, fontWeight = FontWeight.Medium))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val m = Modifier.weight(1f)
            when (line.kind) {
                SettleKind.Pay -> ActionPill(tr("بلّغ إني دفعت", "I paid, let them know"), AppIcon.Bell, ActionStyle.Main, enabled, m) { onIntent(SettleIntent.PayClicked(line)) }
                SettleKind.PayWaiting -> ActionPill(tr("بلّغت إنك دفعت · مستني التأكيد", "Told them · waiting to confirm"), AppIcon.Clock, ActionStyle.Waiting, enabled, m) { onIntent(SettleIntent.WaitingClicked(line)) }
                SettleKind.Owed -> {
                    ActionPill(tr("وصلني", "Got it"), AppIcon.Check, ActionStyle.Soft, enabled, m) { onIntent(SettleIntent.ReceivedClicked(line)) }
                    when {
                        line.person.isGhost -> ActionPill(tr("واتساب", "WhatsApp"), AppIcon.Chat, ActionStyle.Main, enabled, m) { onIntent(SettleIntent.RemindClicked(line)) }
                        line.remindedToday -> ActionPill(tr("اتبعت تذكير", "Reminded"), AppIcon.Clock, ActionStyle.Waiting, false, m) { }
                        else -> ActionPill(tr("ابعت تذكير", "Remind"), AppIcon.Bell, ActionStyle.Main, enabled, m) { onIntent(SettleIntent.RemindClicked(line)) }
                    }
                }
                SettleKind.Answer -> {
                    ActionPill(tr("وصلني", "Got it"), AppIcon.Check, ActionStyle.Main, enabled, m) { onIntent(SettleIntent.ReceivedClicked(line)) }
                    ActionPill(tr("لسه موصلنيش", "Not yet"), null, ActionStyle.Soft, enabled, m) { onIntent(SettleIntent.NotReceivedClicked(line)) }
                }
            }
        }
    }
}

/** Photo (or initial) inside a coloured ring with a small gap. */
@Composable
private fun RingAvatar(person: Member, size: Dp, ring: Color) {
    val i = person.name.sumOf { it.code } % 4
    Box(Modifier.size(size + 10.dp).border(2.5.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
        AvatarImage(person.avatarUrl, person.name, size, AppColors.Avatar[i], AppColors.OnAction)
    }
}

private enum class ActionStyle { Main, Soft, Waiting }

/** 44dp pill used in pairs inside the cards (smaller type than [PillButton]). */
@Composable
private fun ActionPill(text: String, icon: AppIcon?, style: ActionStyle, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(999.dp)
    val ink = when (style) { ActionStyle.Main -> AppColors.OnAction; ActionStyle.Soft -> AppColors.Text; ActionStyle.Waiting -> AppColors.Text2 }
    val look = when (style) {
        ActionStyle.Main -> Modifier.background(AppColors.Action)
        ActionStyle.Soft -> Modifier.background(AppColors.Bg3)
        ActionStyle.Waiting -> Modifier.border(1.dp, AppColors.Border, shape)
    }
    Row(
        modifier.height(44.dp).alpha(if (enabled || style == ActionStyle.Waiting) 1f else 0.5f).clip(shape).then(look).clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) AppIconView(icon, size = 17.dp, tint = ink)
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AllSettled() {
    Column(Modifier.fillMaxWidth().padding(top = 130.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(88.dp).clip(RoundedCornerShape(30.dp)).background(AppColors.Mint), contentAlignment = Alignment.Center) { AppIconView(AppIcon.Check, size = 40.dp, tint = AppColors.OnMint) }
        Text(tr("كله متسوّي", "All settled up"), style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold))
        Text(tr("مفيش فلوس ليك ولا عليك في أي جروب.", "Nobody owes you and you owe nobody."), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2, fontSize = 15.sp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun Skeleton() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { repeat(2) { SkeletonBox(height = 68.dp, radius = 18.dp, modifier = Modifier.weight(1f)) } }
    SkeletonBox(height = 200.dp, radius = 22.dp)
    SkeletonBox(height = 200.dp, radius = 22.dp)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Dialogs(uiState: SettleUiState, onIntent: (SettleIntent) -> Unit) {
    val dismiss = { onIntent(SettleIntent.DialogDismissed) }
    uiState.paying?.let { line ->
        ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = AppColors.Card) { PaidSheet(line, onIntent) }
    }
    uiState.receiving?.let { line ->
        ConfirmDialog(
            tr("وصلك ${line.cash} من ${line.person.name}؟", "Did you get ${line.cash} from ${line.person.name}?"),
            tr("الحساب ده هيتقفل عندكم انتو الاتنين.", "This closes the debt for both of you."),
            tr("وصلني", "Got it"), { onIntent(SettleIntent.ReceivedConfirmed) }, dismiss, cancelLabel = tr("لسه", "Not yet"),
        )
    }
    uiState.waiting?.let { line ->
        val again = line.claim?.canNudge == true
        ConfirmDialog(
            tr("مستنيين تأكيد ${line.person.name}", "Waiting for ${line.person.name}"),
            if (again) tr("تقدر تبعت الإشعار تاني، أو تلغي البلاغ لو مدفعتش.", "You can send the notification again, or take it back if you didn't pay.")
            else tr("الإشعار اتبعت النهارده. تقدر تبعته تاني بكرة، أو تلغي البلاغ لو مدفعتش.", "The notification went out today. You can send it again tomorrow, or take it back if you didn't pay."),
            if (again) tr("ابعت تاني", "Send again") else tr("تمام", "OK"),
            { if (again) onIntent(SettleIntent.NudgeClicked) else dismiss() }, dismiss,
            cancelLabel = tr("الغي البلاغ", "Take it back"), onCancel = { onIntent(SettleIntent.CancelClaimClicked) },
        )
    }
}

/** "Did you pay?": last look before the other person is told. */
@Composable
internal fun PaidSheet(line: SettleLine, onIntent: (SettleIntent) -> Unit) {
    val ghost = line.person.isGhost
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 22.dp).padding(bottom = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        RingAvatar(line.person, 64.dp, AppColors.Green)
        Text(tr("دفعت لـ${line.person.name} ${line.cash}؟", "Did you pay ${line.person.name} ${line.cash}?"), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
        Text(
            if (ghost) tr("${line.person.name} من غير حساب على Split، فالدفعة هتتسجّل على طول وهتقدر تبلّغ على واتساب.", "${line.person.name} has no Split account, so the payment is recorded right away and you can tell them on WhatsApp.")
            else tr("هيوصل إشعار بالمبلغ، والحساب بيتقفل بعد التأكيد إن الفلوس وصلت.", "They get a notification with the amount. The debt closes once they confirm the money arrived."),
            style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2, fontSize = 14.sp), textAlign = TextAlign.Center,
        )
        line.person.instapayAddress?.let { address ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppColors.Bg3).clickable(role = Role.Button) { onIntent(SettleIntent.CopyInstapayClicked) }.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(tr("عنوان إنستاباي", "InstaPay address"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp))
                    Text(address, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AppIconView(AppIcon.Copy, size = 17.dp, tint = AppColors.Gold)
                Text(tr("انسخ", "Copy"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
            }
        }
        ActionPill(if (ghost) tr("آه، سجّل إني دفعت", "Yes, record it") else tr("آه، بلّغ إني دفعت", "Yes, let them know"), if (ghost) AppIcon.Check else AppIcon.Bell, ActionStyle.Main, true, Modifier.fillMaxWidth()) { onIntent(SettleIntent.PayConfirmed) }
        TextLink(tr("لسه مدفعتش", "Not yet"), { onIntent(SettleIntent.DialogDismissed) }, color = AppColors.Text2)
    }
}
