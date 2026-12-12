package com.billsplitter.app.feature.groups.presentation

import com.billsplitter.app.core.i18n.tr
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
    onNavigateToPro: () -> Unit,
    onNavigateToReceiptStudio: () -> Unit,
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
            GroupDetailUiEffect.Navigation.NavigateBack -> onNavigateBack()
            GroupDetailUiEffect.Navigation.ToAddExpense -> onNavigateToAddExpense()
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

    GroupDetailContent(uiState, snackbar, viewModel::onIntent)
}

/** Figma P3. */
@Composable
private fun ReadOnlyBanner(onUpgrade: () -> Unit) {
    Banner(BannerKind.Warning, tr("🔒 الجروب ده للقراءة بس. اشتراك Pro خلص، فمقدرش تضيف أو تعدّل أو تسوّي فيه. كل بياناتك محفوظة.", "🔒 This group is read-only. The Pro subscription ended, so you can't add, edit or settle. All your data is safe."))
    GoldButton(tr("جدّد Pro", "Renew Pro"), onUpgrade, Modifier.fillMaxWidth())
}

private fun money(cents: Long, currency: String) = "${cents.formatCents()} ${if (currency == "EGP") tr("ج.م", "EGP") else currency}"

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Text2), modifier = Modifier.fillMaxWidth())
}

/** Settlement due date row. Only the owner can tap it to change the date. */
@Composable
private fun DueDateRow(d: GroupDetail, onIntent: (GroupDetailIntent) -> Unit) {
    val now = nowMs()
    PersonRow(
        avatar = "📅", colorIndex = 0, name = tr("موعد التسوية", "Settlement date"),
        caption = d.dueDate?.let { dueCaption(it, now) } ?: if (d.iAmOwner) tr("اضغط عشان تحدد موعد", "Tap to set a date") else tr("صاحب الجروب لسه ماحددش موعد", "The group owner hasn't set a date yet"),
        trailing = null,
        onClick = if (d.iAmOwner) ({ onIntent(GroupDetailIntent.DueDateClicked) }) else null,
    )
}

private fun colorOf(id: String) = id.hashCode().let { if (it < 0) -it else it }

@Composable
private fun GroupDetailContent(uiState: GroupDetailUiState, snackbar: SnackbarHostState, onIntent: (GroupDetailIntent) -> Unit) {
    val d = uiState.detail
    val me = d?.members?.firstOrNull { it.isMe }
    val settle = d != null && uiState.view == GroupView.Settle && uiState.inviteCode == null
    val myTransfer = uiState.transfers.firstOrNull { it.fromId == me?.id }
    val owedToMe = uiState.transfers.firstOrNull { it.toId == me?.id }
    val owedName = owedToMe?.let { t -> d?.members?.firstOrNull { it.id == t.fromId }?.name }
    val invite = uiState.inviteCode != null && d != null

    when {
        invite -> StepScaffold(
            snackbar = snackbar, title = tr("دعوة أعضاء", "Invite members"),
            subtitle = if (uiState.inviteForName != null) tr("الكود ده مخصوص لـ ${uiState.inviteForName}", "This code is reserved for ${uiState.inviteForName}") else tr("شارك اللينك أو الكود مع صحابك", "Share the link or the code with your friends"),
            bottomLabel = tr("شارك اللينك", "Share link"), onBottomClick = { onIntent(GroupDetailIntent.ShareInviteClicked) },
            secondaryLabel = tr("تمام", "OK"), onBack = { onIntent(GroupDetailIntent.CloseInviteClicked) },
            topBack = { onIntent(GroupDetailIntent.CloseInviteClicked) },
        ) {
            LabeledField(tr("كود الجروب", "Group code")) { AppField(InviteLinks.display(uiState.inviteCode.orEmpty()), {}, "", Modifier.fillMaxWidth(), readOnly = true) }
            FeatureRow(AppIcon.Users, tr("شارك اللينك", "Share link"), tr("بيفتح التطبيق مباشرة", "Opens the app directly"), tint = AppColors.Sky)
            FeatureRow(AppIcon.Check, tr("اتزامن تلقائي", "Syncs automatically"), tr("كل واحد يشوف حسابه فورًا", "Everyone sees their balance instantly"))
            Text(
                if (uiState.inviteForName != null) tr("الكود بيشتغل مرة واحدة، وبيربط صاحبه بالاسم ده وبكل مصاريفه.", "The code works once and links its owner to this name and all their expenses.")
                else tr("صالح 7 أيام ولحد 20 شخص. ابعته للناس اللي تثق فيهم.", "Valid for 7 days and up to 20 people. Send it only to people you trust."),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        settle -> StepScaffold(
            snackbar = snackbar, title = tr("تسوية الحسابات", "Settle up"), subtitle = tr("مين يدفع لمين", "Who pays whom"),
            bottomLabel = if (d?.iAmOwner == true) tr("سجّلت إني دفعت", "I paid") else null, bottomEnabled = myTransfer != null && !uiState.isBusy,
            onBottomClick = { myTransfer?.let { onIntent(GroupDetailIntent.SettleClicked(it)) } },
            secondaryLabel = if (owedName != null) tr("ذكّر $owedName", "Remind $owedName") else tr("رجوع", "Back"),
            onBack = if (owedToMe != null) ({ onIntent(GroupDetailIntent.ReminderClicked(owedToMe)) }) else null,
            topBack = { onIntent(GroupDetailIntent.SettleClosed) },
        ) {
            val total = uiState.transfers.sumOf { it.amountCents }
            TotalCard(tr("إجمالي المتبقي", "Total remaining"), money(total, d!!.currency), tr("بين ${d.members.size} أعضاء", "Among ${d.members.size} members"))
            if (uiState.actionError != null) Banner(BannerKind.Error, uiState.actionError)
            DueDateRow(d, onIntent)
            val overdue = d.dueDate?.let { (daysUntil(it, nowMs()) ?: 0) < 0 } == true
            if (overdue && uiState.transfers.isNotEmpty()) Banner(BannerKind.Warning, tr("عدّى موعد التسوية. ادفعوا اللي عليكم وسجّلوه هنا.", "The settlement date has passed. Pay what you owe and record it here."))
            SectionLabel(tr("المطلوب", "Owed"))
            if (uiState.transfers.isEmpty()) {
                Banner(BannerKind.Info, tr("كله متسوّي، محدش عليه حاجة لحد.", "All settled, nobody owes anything."))
            } else {
                uiState.transfers.forEach { t ->
                    val from = d.members.firstOrNull { it.id == t.fromId }
                    val to = d.members.firstOrNull { it.id == t.toId }
                    val title = when {
                        from?.isMe == true -> tr("تدفع لـ ${to?.name.orEmpty()}", "You pay ${to?.name.orEmpty()}")
                        to?.isMe == true -> tr("${from?.name.orEmpty()} تدفع لك", "${from?.name.orEmpty()} pays you")
                        else -> tr("${from?.name.orEmpty()} تدفع لـ ${to?.name.orEmpty()}", "${from?.name.orEmpty()} pays ${to?.name.orEmpty()}")
                    }
                    PersonRow(
                        avatar = from?.name?.take(1).orEmpty().ifBlank { "👤" }, colorIndex = colorOf(t.fromId), name = title,
                        trailing = t.amountCents.formatCents(),
                        caption = if (d.iAmOwner) tr("اضغط لتسجيل التسوية", "Tap to record the payment") else tr("تحويل أو كاش", "Transfer or cash"),
                        onClick = if (d.iAmOwner) ({ onIntent(GroupDetailIntent.SettleClicked(t)) }) else null,
                    )
                    if (from?.isMe == true && to?.instapayAddress != null) {
                        SoftButton(tr("ادفع بـ InstaPay", "Pay with InstaPay"), { onIntent(GroupDetailIntent.InstapayClicked(t)) }, Modifier.fillMaxWidth())
                    }
                }
                Banner(BannerKind.Info, if (d.iAmOwner) tr("الدفع بيحصل برا التطبيق، سجّله هنا بعد ما تتأكد إنه اتدفع.", "Payment happens outside the app. Record it here once you've confirmed it was paid.") else tr("الدفع بيحصل برا التطبيق. صاحب الجروب هو اللي بيسجّل إن التسوية تمت.", "Payment happens outside the app. The group owner records that the settlement is done."))
            }
        }
        else -> StepScaffold(
            snackbar = snackbar,
            title = d?.name,
            subtitle = d?.let { tr("${it.members.size} أعضاء · ${it.expenses.size} مصروف", "${it.members.size} members · ${it.expenses.size} expenses") },
            bottomLabel = if (d != null) (if (d.writable) tr("إضافة مصروف", "Add expense") else tr("إضافة مصروف 🔒", "Add expense 🔒")) else null, bottomEnabled = !uiState.isBusy && d?.writable != false,
            onBottomClick = { onIntent(GroupDetailIntent.AddExpenseClicked) },
            topBack = { onIntent(GroupDetailIntent.BackClicked) },
        ) {
            when {
                d == null && uiState.isLoading -> LoadingBlock()
                d == null -> {
                    EmptyState(AppIcon.WifiOff, tr("مش قادر أفتح الجروب", "Can't open the group"), uiState.errorMessage ?: tr("حصل خطأ", "Something went wrong"))
                    SoftButton(tr("جرّب تاني", "Try again"), { onIntent(GroupDetailIntent.RetryClicked) }, Modifier.fillMaxWidth())
                }
                else -> {
                    if (!d.writable) ReadOnlyBanner { onIntent(GroupDetailIntent.UpgradeClicked) }
                    val bal = me?.balanceCents ?: 0L
                    TotalCard(
                        tr("رصيدك في الجروب", "Your balance in the group"),
                        when { bal > 0 -> tr("لك ${money(bal, d.currency)}", "You're owed ${money(bal, d.currency)}"); bal < 0 -> tr("عليك ${money(-bal, d.currency)}", "You owe ${money(-bal, d.currency)}"); else -> tr("متسوّي", "Settled") },
                        tr("من ${d.expenses.size} مصاريف", "From ${d.expenses.size} expenses"),
                    )
                    PersonRow(
                        avatar = "⚖️", colorIndex = 0, name = tr("تسوية الحسابات", "Settle up"),
                        caption = if (uiState.transfers.isEmpty()) tr("كله متسوّي", "All settled") else tr("${uiState.transfers.size} تحويلات مطلوبة", "${uiState.transfers.size} transfers needed"),
                        trailing = null, onClick = { onIntent(GroupDetailIntent.SettleOpened) },
                    )
                    if (uiState.transfers.isNotEmpty()) {
                        SoftButton(tr("ذكّر الكل بالدفع", "Remind everyone to pay"), { onIntent(GroupDetailIntent.RemindAllClicked) }, Modifier.fillMaxWidth())
                    }
                    DueDateRow(d, onIntent)
                    val overdue = d.dueDate?.let { (daysUntil(it, nowMs()) ?: 0) < 0 } == true
                    if (overdue && uiState.transfers.isNotEmpty()) Banner(BannerKind.Warning, tr("عدّى موعد التسوية. افتح تسوية الحسابات وادفع اللي عليك.", "The settlement date has passed. Open Settle up and pay what you owe."))
                    if (uiState.actionError != null) Banner(BannerKind.Error, uiState.actionError)
                    if (uiState.errorMessage != null) Banner(BannerKind.Error, uiState.errorMessage)
                    SectionLabel(tr("آخر المصاريف", "Recent expenses"))
                    if (d.expenses.isEmpty()) {
                        Banner(BannerKind.Info, tr("لسه مفيش مصاريف. اضغط \"إضافة مصروف\" وحدد مين دفع ومين شارك.", "No expenses yet. Tap \"Add expense\" and choose who paid and who shared."))
                    } else {
                        d.expenses.forEach { e ->
                            PersonRow(
                                avatar = e.paidByName.take(1).ifBlank { "👤" }, colorIndex = colorOf(e.paidById), name = e.title,
                                caption = tr("دفعها ${e.paidByName}", "Paid by ${e.paidByName}"), trailing = e.amountCents.formatCents(),
                                trailingContent = if (e.canDelete) ({ DelButton { onIntent(GroupDetailIntent.DeleteExpenseClicked(e.id)) } }) else null,
                            )
                        }
                    }

                    SectionLabel(tr("الأعضاء", "Members"))
                    d.members.forEach { m ->
                        val balance = when {
                            m.balanceCents > 0 -> tr("له ${money(m.balanceCents, d.currency)}", "Is owed ${money(m.balanceCents, d.currency)}")
                            m.balanceCents < 0 -> tr("عليه ${money(-m.balanceCents, d.currency)}", "Owes ${money(-m.balanceCents, d.currency)}")
                            else -> tr("متسوّي", "Settled")
                        }
                        val ghostInvite = d.iAmOwner && m.isGhost
                        PersonRow(
                            avatar = m.name.take(1).ifBlank { "👤" }, colorIndex = colorOf(m.id),
                            name = m.name + if (m.isMe) tr(" (أنت)", " (you)") else "",
                            caption = if (ghostInvite) tr("$balance · اضغط للدعوة", "$balance · tap to invite") else if (m.isOwner) tr("$balance · صاحب الجروب", "$balance · group owner") else balance,
                            trailing = null,
                            onClick = if (ghostInvite) ({ onIntent(GroupDetailIntent.InviteForMemberClicked(m.id)) }) else null,
                            trailingContent = if (d.iAmOwner && !m.isMe) ({ DelButton { onIntent(GroupDetailIntent.RemoveMemberClicked(m.id)) } }) else null,
                        )
                    }
                    if (d.iAmOwner && d.writable) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SoftButton(tr("دعوة أعضاء", "Invite members"), { onIntent(GroupDetailIntent.InviteClicked) }, Modifier.weight(1f))
                            SoftButton(tr("أضف بالاسم", "Add by name"), { onIntent(GroupDetailIntent.AddGhostClicked) }, Modifier.weight(1f))
                        }
                    }
                    if (uiState.showAddGhost) GhostCard(uiState, onIntent)

                    if (d.expenses.isNotEmpty()) SoftButton(tr("🧾 شارك حساب الجروب", "🧾 Share group summary"), { onIntent(GroupDetailIntent.ShareReceiptClicked) }, Modifier.fillMaxWidth())
                    if (d.settlements.isNotEmpty()) {
                        SectionLabel(tr("التسويات اللي حصلت", "Settlements made"))
                        d.settlements.forEach { s ->
                            PersonRow(
                                avatar = s.fromName.take(1).ifBlank { "👤" }, colorIndex = colorOf(s.fromName),
                                name = "${s.fromName} ← ${s.toName}", caption = s.date, trailing = s.amountCents.formatCents(),
                            )
                        }
                    }
                    if (d.iAmOwner && d.writable) SoftButton(tr("إلغاء كل لينكات الدعوة", "Revoke all invite links"), { onIntent(GroupDetailIntent.RevokeInvitesClicked) }, Modifier.fillMaxWidth())
                    DangerButton(tr("اطلع من الجروب", "Leave the group"), { onIntent(GroupDetailIntent.LeaveClicked) }, Modifier.fillMaxWidth())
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
        tr("تشيل العضو ده؟", "Remove this member?"), tr("لو عليه مصاريف هيفضل ظاهر كاسم بس، ولو مفيش هيتمسح.", "If they have expenses they stay as a name only; otherwise they're deleted."), tr("شيله", "Remove"),
        { onIntent(GroupDetailIntent.RemoveMemberConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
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
