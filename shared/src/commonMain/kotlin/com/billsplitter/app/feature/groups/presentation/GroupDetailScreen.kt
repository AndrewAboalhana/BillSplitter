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
import com.billsplitter.app.core.ui.CompactButton
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.deeplink.InviteLinks
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.Avatar
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.DangerButton
import com.billsplitter.app.core.ui.DelButton
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.ListCard
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.SecTitle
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
    viewModel: GroupDetailViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val share = koinInject<PlatformShare>()

    LaunchedEffect(Unit) { viewModel.onIntent(GroupDetailIntent.Refresh) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            GroupDetailUiEffect.Navigation.NavigateBack -> onNavigateBack()
            GroupDetailUiEffect.Navigation.ToAddExpense -> onNavigateToAddExpense()
            is GroupDetailUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is GroupDetailUiEffect.Ui.ShareText -> share.shareText(effect.text)
        }
    }

    GroupDetailContent(uiState, snackbar, viewModel::onIntent)
}

private fun money(cents: Long, currency: String) = "${cents.formatCents()} ${if (currency == "EGP") "ج.م" else currency}"

@Composable
private fun GroupDetailContent(uiState: GroupDetailUiState, snackbar: SnackbarHostState, onIntent: (GroupDetailIntent) -> Unit) {
    val d = uiState.detail
    StepScaffold(snackbar = snackbar, onBack = { onIntent(GroupDetailIntent.BackClicked) }) {
        when {
            d == null && uiState.isLoading -> LoadingBlock()
            d == null -> EmptyState(
                "📡", "مش قادر أفتح الجروب", uiState.errorMessage ?: "حصل خطأ", action = "↩ جرّب تاني" to { onIntent(GroupDetailIntent.RetryClicked) },
            )
            else -> {
                Header(d)
                if (uiState.actionError != null) InlineError(uiState.actionError)
                if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
                GoldButton("➕ أضف مصروف", { onIntent(GroupDetailIntent.AddExpenseClicked) }, Modifier.fillMaxWidth(), enabled = !uiState.isBusy)
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GhostButton("ادعُ أصحابك", { onIntent(GroupDetailIntent.InviteClicked) }, Modifier.fillMaxWidth())
                    GhostButton("أضف بالاسم", { onIntent(GroupDetailIntent.AddGhostClicked) }, Modifier.fillMaxWidth())
                }
                if (uiState.inviteCode != null) InviteCard(uiState.inviteCode, uiState.inviteForName, d.name, onIntent)
                if (uiState.showAddGhost) GhostCard(uiState, onIntent)

                SecTitle("👥 الأعضاء والحسابات")
                d.members.forEach { MemberRow(it, d.currency, d.iAmOwner, onIntent) }

                if (uiState.transfers.isNotEmpty()) {
                    SecTitle("💸 التسويات المقترحة")
                    uiState.transfers.forEach { TransferRow(it, d, onIntent) }
                } else if (d.expenses.isNotEmpty()) {
                    Hint("✅ كله متسوّي — محدش عليه حاجة لحد.")
                }

                SecTitle("🧾 المصاريف")
                if (d.expenses.isEmpty()) {
                    EmptyState("🧾", "لسه مفيش مصاريف", "اضغط \"أضف مصروف\" وحدد مين دفع ومين شارك.")
                } else {
                    d.expenses.forEach { ExpenseRow(it, d.currency, onIntent) }
                }

                if (d.settlements.isNotEmpty()) {
                    SecTitle("🤝 التسويات اللي حصلت")
                    d.settlements.forEach { SettlementRow(it, d.currency) }
                }

                if (d.iAmOwner) GhostButton("إلغاء كل لينكات الدعوة", { onIntent(GroupDetailIntent.RevokeInvitesClicked) }, Modifier.fillMaxWidth())
                DangerButton("🚪 اطلع من الجروب", { onIntent(GroupDetailIntent.LeaveClicked) }, Modifier.fillMaxWidth())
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
    val settle = uiState.confirmSettle
    if (settle != null && d != null) {
        val from = d.members.firstOrNull { it.id == settle.fromId }?.name.orEmpty()
        val to = d.members.firstOrNull { it.id == settle.toId }?.name.orEmpty()
        ConfirmDialog(
            "تسجّل التسوية؟", "$from دفع ${money(settle.amountCents, d.currency)} لـ $to.", "تمام، اتدفع",
            { onIntent(GroupDetailIntent.SettleConfirmed) }, { onIntent(GroupDetailIntent.DialogDismissed) },
        )
    }
}

@Composable
private fun Header(d: GroupDetail) {
    GoldPanel(strong = true) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(d.name, style = MaterialTheme.typography.titleLarge.copy(color = AppColors.OnHero), textAlign = TextAlign.Center)
            Text("${d.members.size} أعضاء · ${d.expenses.size} مصروف", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun InviteCard(code: String, forName: String?, groupName: String, onIntent: (GroupDetailIntent) -> Unit) {
    AppCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (forName != null) "دعوة لـ $forName" else "كود دعوة \"$groupName\"", style = MaterialTheme.typography.titleMedium)
            Text(
                InviteLinks.display(code),
                style = MaterialTheme.typography.headlineSmall.copy(color = AppColors.Gold, letterSpacing = 3.sp),
            )
            Text(
                if (forName != null) "الكود بيشتغل مرة واحدة، وبيربط صاحبه بالاسم ده وبكل مصاريفه."
                else "صالح 7 أيام ولحد 20 شخص. أي حد معاه الكود يقدر يدخل — ابعته للناس اللي تثق فيهم.",
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp), textAlign = TextAlign.Center,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("تمام", { onIntent(GroupDetailIntent.CloseInviteClicked) }, Modifier.weight(1f))
                GoldButton("📤 شارك", { onIntent(GroupDetailIntent.ShareInviteClicked) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GhostCard(uiState: GroupDetailUiState, onIntent: (GroupDetailIntent) -> Unit) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("ضيف حد بالاسم", style = MaterialTheme.typography.titleMedium)
            Text("مفيد لو صاحبك لسه معندوش حساب. تقدر تبعتله دعوة بعدين وياخد نفس الاسم بكل مصاريفه.", style = MaterialTheme.typography.bodySmall)
            AppField(uiState.ghostName, { onIntent(GroupDetailIntent.GhostNameChanged(it)) }, "اسمه", Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("إلغاء", { onIntent(GroupDetailIntent.GhostCancelled) }, Modifier.weight(1f))
                GoldButton("إضافة", { onIntent(GroupDetailIntent.GhostConfirmed) }, Modifier.weight(1f), enabled = !uiState.isBusy)
            }
        }
    }
}

@Composable
private fun MemberRow(m: Member, currency: String, iAmOwner: Boolean, onIntent: (GroupDetailIntent) -> Unit) {
    ListCard {
        Avatar(m.name.take(1).ifBlank { "👤" }, m.id.hashCode().let { if (it < 0) -it else it })
        Column(Modifier.weight(1f)) {
            Text(m.name + if (m.isMe) " (أنت)" else "", style = MaterialTheme.typography.titleMedium)
            val tag = when {
                m.isOwner -> "👑 صاحب الجروب"
                m.isGhost -> "بدون حساب"
                else -> null
            }
            if (tag != null) Text(tag, style = MaterialTheme.typography.labelMedium)
            if (iAmOwner && m.isGhost) {
                Text(
                    "ادعُه ليأخد الاسم ده ›",
                    style = MaterialTheme.typography.labelMedium.copy(color = AppColors.Gold),
                    modifier = Modifier.clickableNoRipple { onIntent(GroupDetailIntent.InviteForMemberClicked(m.id)) },
                )
            }
        }
        val c = when { m.balanceCents > 0 -> AppColors.Green; m.balanceCents < 0 -> AppColors.Red; else -> AppColors.Text2 }
        Text(
            when {
                m.balanceCents > 0 -> "له ${money(m.balanceCents, currency)}"
                m.balanceCents < 0 -> "عليه ${money(-m.balanceCents, currency)}"
                else -> "متسوّي"
            },
            style = MaterialTheme.typography.labelLarge.copy(color = c),
        )
        if (iAmOwner && !m.isMe) DelButton { onIntent(GroupDetailIntent.RemoveMemberClicked(m.id)) }
    }
}

@Composable
private fun TransferRow(t: Transfer, d: GroupDetail, onIntent: (GroupDetailIntent) -> Unit) {
    val from = d.members.firstOrNull { it.id == t.fromId }
    val to = d.members.firstOrNull { it.id == t.toId }
    ListCard {
        Column(Modifier.weight(1f)) {
            Text("${from?.name.orEmpty()} ← ${to?.name.orEmpty()}", style = MaterialTheme.typography.titleMedium)
            Text(money(t.amountCents, d.currency), style = MaterialTheme.typography.bodySmall)
        }
        CompactButton("تم الدفع", { onIntent(GroupDetailIntent.SettleClicked(t)) })
    }
}

@Composable
private fun ExpenseRow(e: GroupExpense, currency: String, onIntent: (GroupDetailIntent) -> Unit) {
    ListCard {
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.titleMedium)
            Text("دفعها ${e.paidByName} · ${e.date}", style = MaterialTheme.typography.bodySmall)
        }
        Text(money(e.amountCents, currency), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold))
        if (e.canDelete) DelButton { onIntent(GroupDetailIntent.DeleteExpenseClicked(e.id)) }
    }
}

@Composable
private fun SettlementRow(s: GroupSettlement, currency: String) {
    ListCard {
        Column(Modifier.weight(1f)) {
            Text("${s.fromName} ← ${s.toName}", style = MaterialTheme.typography.titleMedium)
            Text(s.date, style = MaterialTheme.typography.bodySmall)
        }
        Text(money(s.amountCents, currency), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Green))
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
