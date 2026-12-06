package com.billsplitter.app.feature.groups.presentation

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
    Banner(BannerKind.Warning, "🔒 الجروب ده للقراءة بس. اشتراك Pro خلص، فمقدرش تضيف أو تعدّل أو تسوّي فيه. كل بياناتك محفوظة.")
    GoldButton("جدّد Pro", onUpgrade, Modifier.fillMaxWidth())
}

private fun money(cents: Long, currency: String) = "${cents.formatCents()} ${if (currency == "EGP") "ج.م" else currency}"

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Text2), modifier = Modifier.fillMaxWidth())
}

/** Settlement due date row. Only the owner can tap it to change the date. */
@Composable
private fun DueDateRow(d: GroupDetail, onIntent: (GroupDetailIntent) -> Unit) {
    val now = nowMs()
    PersonRow(
        avatar = "📅", colorIndex = 0, name = "موعد التسوية",
        caption = d.dueDate?.let { dueCaption(it, now) } ?: if (d.iAmOwner) "اضغط عشان تحدد موعد" else "صاحب الجروب لسه ماحددش موعد",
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
            snackbar = snackbar, title = "دعوة أعضاء",
            subtitle = if (uiState.inviteForName != null) "الكود ده مخصوص لـ ${uiState.inviteForName}" else "شارك اللينك أو الكود مع صحابك",
            bottomLabel = "شارك اللينك", onBottomClick = { onIntent(GroupDetailIntent.ShareInviteClicked) },
            secondaryLabel = "تمام", onBack = { onIntent(GroupDetailIntent.CloseInviteClicked) },
            topBack = { onIntent(GroupDetailIntent.CloseInviteClicked) },
        ) {
            LabeledField("كود الجروب") { AppField(InviteLinks.display(uiState.inviteCode.orEmpty()), {}, "", Modifier.fillMaxWidth(), readOnly = true) }
            FeatureRow(AppIcon.Users, "شارك اللينك", "بيفتح التطبيق مباشرة", tint = AppColors.Sky)
            FeatureRow(AppIcon.Check, "اتزامن تلقائي", "كل واحد يشوف حسابه فورًا")
            Text(
                if (uiState.inviteForName != null) "الكود بيشتغل مرة واحدة، وبيربط صاحبه بالاسم ده وبكل مصاريفه."
                else "صالح 7 أيام ولحد 20 شخص. ابعته للناس اللي تثق فيهم.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        settle -> StepScaffold(
            snackbar = snackbar, title = "تسوية الحسابات", subtitle = "مين يدفع لمين",
            bottomLabel = if (d?.iAmOwner == true) "سجّلت إني دفعت" else null, bottomEnabled = myTransfer != null && !uiState.isBusy,
            onBottomClick = { myTransfer?.let { onIntent(GroupDetailIntent.SettleClicked(it)) } },
            secondaryLabel = if (owedName != null) "ذكّر $owedName" else "رجوع",
            onBack = if (owedToMe != null) ({ onIntent(GroupDetailIntent.ReminderClicked(owedToMe)) }) else null,
            topBack = { onIntent(GroupDetailIntent.SettleClosed) },
        ) {
            val total = uiState.transfers.sumOf { it.amountCents }
            TotalCard("إجمالي المتبقي", money(total, d!!.currency), "بين ${d.members.size} أعضاء")
            if (uiState.actionError != null) Banner(BannerKind.Error, uiState.actionError)
            DueDateRow(d, onIntent)
            val overdue = d.dueDate?.let { (daysUntil(it, nowMs()) ?: 0) < 0 } == true
            if (overdue && uiState.transfers.isNotEmpty()) Banner(BannerKind.Warning, "عدّى موعد التسوية. ادفعوا اللي عليكم وسجّلوه هنا.")
            SectionLabel("المطلوب")
            if (uiState.transfers.isEmpty()) {
                Banner(BannerKind.Info, "كله متسوّي، محدش عليه حاجة لحد.")
            } else {
                uiState.transfers.forEach { t ->
                    val from = d.members.firstOrNull { it.id == t.fromId }
                    val to = d.members.firstOrNull { it.id == t.toId }
                    val title = when {
                        from?.isMe == true -> "تدفع لـ ${to?.name.orEmpty()}"
                        to?.isMe == true -> "${from?.name.orEmpty()} تدفع لك"
                        else -> "${from?.name.orEmpty()} تدفع لـ ${to?.name.orEmpty()}"
                    }
                    PersonRow(
                        avatar = from?.name?.take(1).orEmpty().ifBlank { "👤" }, colorIndex = colorOf(t.fromId), name = title,
                        trailing = t.amountCents.formatCents(),
                        caption = if (d.iAmOwner) "اضغط لتسجيل التسوية" else "تحويل أو كاش",
                        onClick = if (d.iAmOwner) ({ onIntent(GroupDetailIntent.SettleClicked(t)) }) else null,
                    )
                    if (from?.isMe == true && to?.instapayAddress != null) {
                        SoftButton("ادفع بـ InstaPay", { onIntent(GroupDetailIntent.InstapayClicked(t)) }, Modifier.fillMaxWidth())
                    }
                }
                Banner(BannerKind.Info, if (d.iAmOwner) "الدفع بيحصل برا التطبيق، سجّله هنا بعد ما تتأكد إنه اتدفع." else "الدفع بيحصل برا التطبيق. صاحب الجروب هو اللي بيسجّل إن التسوية تمت.")
            }
        }
        else -> StepScaffold(
            snackbar = snackbar,
            title = d?.name,
            subtitle = d?.let { "${it.members.size} أعضاء · ${it.expenses.size} مصروف" },
            bottomLabel = if (d != null) (if (d.writable) "إضافة مصروف" else "إضافة مصروف 🔒") else null, bottomEnabled = !uiState.isBusy && d?.writable != false,
            onBottomClick = { onIntent(GroupDetailIntent.AddExpenseClicked) },
            topBack = { onIntent(GroupDetailIntent.BackClicked) },
        ) {
            when {
                d == null && uiState.isLoading -> LoadingBlock()
                d == null -> {
                    EmptyState(AppIcon.WifiOff, "مش قادر أفتح الجروب", uiState.errorMessage ?: "حصل خطأ")
                    SoftButton("جرّب تاني", { onIntent(GroupDetailIntent.RetryClicked) }, Modifier.fillMaxWidth())
                }
                else -> {
                    if (!d.writable) ReadOnlyBanner { onIntent(GroupDetailIntent.UpgradeClicked) }
                    val bal = me?.balanceCents ?: 0L
                    TotalCard(
                        "رصيدك في الجروب",
                        when { bal > 0 -> "لك ${money(bal, d.currency)}"; bal < 0 -> "عليك ${money(-bal, d.currency)}"; else -> "متسوّي" },
                        "من ${d.expenses.size} مصاريف",
                    )
                    PersonRow(
                        avatar = "⚖️", colorIndex = 0, name = "تسوية الحسابات",
                        caption = if (uiState.transfers.isEmpty()) "كله متسوّي" else "${uiState.transfers.size} تحويلات مطلوبة",
                        trailing = null, onClick = { onIntent(GroupDetailIntent.SettleOpened) },
                    )
                    if (uiState.transfers.isNotEmpty()) {
                        SoftButton("ذكّر الكل بالدفع", { onIntent(GroupDetailIntent.RemindAllClicked) }, Modifier.fillMaxWidth())
                    }
                    DueDateRow(d, onIntent)
                    val overdue = d.dueDate?.let { (daysUntil(it, nowMs()) ?: 0) < 0 } == true
                    if (overdue && uiState.transfers.isNotEmpty()) Banner(BannerKind.Warning, "عدّى موعد التسوية. افتح تسوية الحسابات وادفع اللي عليك.")
                    if (uiState.actionError != null) Banner(BannerKind.Error, uiState.actionError)
                    if (uiState.errorMessage != null) Banner(BannerKind.Error, uiState.errorMessage)
                    SectionLabel("آخر المصاريف")
                    if (d.expenses.isEmpty()) {
                        Banner(BannerKind.Info, "لسه مفيش مصاريف. اضغط \"إضافة مصروف\" وحدد مين دفع ومين شارك.")
                    } else {
                        d.expenses.forEach { e ->
                            PersonRow(
                                avatar = e.paidByName.take(1).ifBlank { "👤" }, colorIndex = colorOf(e.paidById), name = e.title,
                                caption = "دفعها ${e.paidByName}", trailing = e.amountCents.formatCents(),
                                trailingContent = if (e.canDelete) ({ DelButton { onIntent(GroupDetailIntent.DeleteExpenseClicked(e.id)) } }) else null,
                            )
                        }
                    }

                    SectionLabel("الأعضاء")
                    d.members.forEach { m ->
                        val balance = when {
                            m.balanceCents > 0 -> "له ${money(m.balanceCents, d.currency)}"
                            m.balanceCents < 0 -> "عليه ${money(-m.balanceCents, d.currency)}"
                            else -> "متسوّي"
                        }
                        val ghostInvite = d.iAmOwner && m.isGhost
                        PersonRow(
                            avatar = m.name.take(1).ifBlank { "👤" }, colorIndex = colorOf(m.id),
                            name = m.name + if (m.isMe) " (أنت)" else "",
                            caption = if (ghostInvite) "$balance · اضغط للدعوة" else if (m.isOwner) "$balance · صاحب الجروب" else balance,
                            trailing = null,
                            onClick = if (ghostInvite) ({ onIntent(GroupDetailIntent.InviteForMemberClicked(m.id)) }) else null,
                            trailingContent = if (d.iAmOwner && !m.isMe) ({ DelButton { onIntent(GroupDetailIntent.RemoveMemberClicked(m.id)) } }) else null,
                        )
                    }
                    if (d.iAmOwner && d.writable) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SoftButton("دعوة أعضاء", { onIntent(GroupDetailIntent.InviteClicked) }, Modifier.weight(1f))
                            SoftButton("أضف بالاسم", { onIntent(GroupDetailIntent.AddGhostClicked) }, Modifier.weight(1f))
                        }
                    }
                    if (uiState.showAddGhost) GhostCard(uiState, onIntent)

                    if (d.expenses.isNotEmpty()) SoftButton("🧾 شارك حساب الجروب", { onIntent(GroupDetailIntent.ShareReceiptClicked) }, Modifier.fillMaxWidth())
                    if (d.settlements.isNotEmpty()) {
                        SectionLabel("التسويات اللي حصلت")
                        d.settlements.forEach { s ->
                            PersonRow(
                                avatar = s.fromName.take(1).ifBlank { "👤" }, colorIndex = colorOf(s.fromName),
                                name = "${s.fromName} ← ${s.toName}", caption = s.date, trailing = s.amountCents.formatCents(),
                            )
                        }
                    }
                    if (d.iAmOwner && d.writable) SoftButton("إلغاء كل لينكات الدعوة", { onIntent(GroupDetailIntent.RevokeInvitesClicked) }, Modifier.fillMaxWidth())
                    DangerButton("اطلع من الجروب", { onIntent(GroupDetailIntent.LeaveClicked) }, Modifier.fillMaxWidth())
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
                    add("بعد 3 أيام" to { onIntent(GroupDetailIntent.DueDatePicked(3)) })
                    add("بعد أسبوع" to { onIntent(GroupDetailIntent.DueDatePicked(7)) })
                    add("اختار يوم من التقويم" to { onIntent(GroupDetailIntent.DueCalendarClicked) })
                    if (d.dueDate != null) add("شيل الموعد" to { onIntent(GroupDetailIntent.DueDatePicked(null)) })
                }
                ChoiceDialog("موعد التسوية", options, dismiss, dangerLast = d.dueDate != null)
            }
        }
    }
    if (uiState.confirmLeave) ConfirmDialog(
        "تطلع من الجروب؟", "مصاريفك هتفضل ظاهرة لأصحابك باسمك عشان الحسابات تفضل مظبوطة.", "اطلع",
        { onIntent(GroupDetailIntent.LeaveConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
    )
    if (uiState.confirmRemoveMemberId != null) ConfirmDialog(
        "تشيل العضو ده؟", "لو عليه مصاريف هيفضل ظاهر كاسم بس، ولو مفيش هيتمسح.", "شيله",
        { onIntent(GroupDetailIntent.RemoveMemberConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
    )
    if (uiState.confirmDeleteExpenseId != null) ConfirmDialog(
        "تمسح المصروف؟", "هيتعدّل حساب كل الأعضاء.", "امسح",
        { onIntent(GroupDetailIntent.DeleteExpenseConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) }, danger = true,
    )
    val pending = uiState.confirmSettle
    if (pending != null && d != null) {
        val from = d.members.firstOrNull { it.id == pending.fromId }?.name.orEmpty()
        val to = d.members.firstOrNull { it.id == pending.toId }?.name.orEmpty()
        ConfirmDialog(
            "تسجّل التسوية؟", "$from دفع ${money(pending.amountCents, d.currency)} لـ $to.", "تمام، اتدفع",
            { onIntent(GroupDetailIntent.SettleConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) },
        )
    }
}

@Composable
private fun GhostCard(uiState: GroupDetailUiState, onIntent: (GroupDetailIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("ضيف حد بالاسم", style = MaterialTheme.typography.titleLarge)
            Text("مفيد لو صاحبك لسه معندوش حساب. تقدر تبعتله دعوة بعدين وياخد نفس الاسم بكل مصاريفه.", style = MaterialTheme.typography.bodySmall)
            LabeledField("الاسم") { AppField(uiState.ghostName, { onIntent(GroupDetailIntent.GhostNameChanged(it)) }, "اسمه", Modifier.fillMaxWidth()) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftButton("إلغاء", { onIntent(GroupDetailIntent.GhostCancelled) }, Modifier.weight(1f))
                GoldButton("إضافة", { onIntent(GroupDetailIntent.GhostConfirmed) }, Modifier.weight(1f), enabled = !uiState.isBusy)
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
        "g", "رحلة الساحل", "EGP", members,
        listOf(GroupExpense("e", "عشا", 10000, "a", "Andrew", "2026-12-04", canDelete = true)),
        emptyList(), "a", iAmOwner = true,
    )
    AppTheme {
        GroupDetailContent(
            GroupDetailUiState(detail = detail, transfers = listOf(Transfer("b", "a", 3333), Transfer("c", "a", 3333))),
            remember { SnackbarHostState() },
        ) {}
    }
}
