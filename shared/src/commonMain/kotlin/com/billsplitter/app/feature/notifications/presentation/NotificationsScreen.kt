/**
 * NotificationsScreen — opened from the Home bell (canvas "Split — New Identity" › Notifications).
 *
 * Layout (RTL):
 * 1. Top bar: back circle + "الإشعارات".
 * 2. "النهارده" then "قبل كده": one white card each; a row per notification —
 *    40dp tile by kind (new expense = mint receipt, settlement = grey check, due soon / reminder = peach bell),
 *    bold title, body, relative time ("من ساعة", "امبارح"…), coral dot while unread. Tap → that group.
 * 3. "قريباً مع Split": partner offers in the same row style with a lime tag tile.
 * 4. Nothing at all → bell tile + "مفيش إشعارات جديدة".
 * Opening the screen marks everything read (Home bell dot clears). Push delivery comes in phase A3/A4.
 *
 * State: [NotificationsUiState]; actions: [NotificationsIntent]; navigation: [NotificationsUiEffect].
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.IconTile
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.dayLabel
import com.billsplitter.app.core.ui.friendlyDate
import com.billsplitter.app.core.ui.nowMs
import com.billsplitter.app.feature.notifications.domain.model.AppNotification
import com.billsplitter.app.feature.notifications.domain.model.NotificationKind
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToGroup: () -> Unit,
    onNavigateToRoute: (String) -> Unit = {},
    viewModel: NotificationsViewModel = koinViewModel(),
) {
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            NotificationsUiEffect.Navigation.Back -> onNavigateBack()
            NotificationsUiEffect.Navigation.ToGroup -> onNavigateToGroup()
            is NotificationsUiEffect.Navigation.ToRoute -> onNavigateToRoute(effect.key)
        }
    }
    LaunchedEffect(Unit) { viewModel.onIntent(NotificationsIntent.Refresh) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationsContent(uiState, viewModel::onIntent)
}

@Composable
private fun NotificationsContent(uiState: NotificationsUiState, onIntent: (NotificationsIntent) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    val now = nowMs()
    val today = uiState.items.filter { dayLabel(it.createdAtMs, now) == tr("النهارده", "Today") }
    val earlier = uiState.items - today.toSet()
    uiState.openOffer?.let { com.billsplitter.app.feature.offers.presentation.OfferDetailsSheet(it) { onIntent(NotificationsIntent.OfferDismissed) } }
    StepScaffold(snackbar = snackbar, title = tr("الإشعارات", "Notifications"), topBack = { onIntent(NotificationsIntent.BackClicked) }) {
        if (today.isNotEmpty()) Section(tr("النهارده", "Today"), today, now, onIntent)
        if (earlier.isNotEmpty()) Section(tr("قبل كده", "Earlier"), earlier, now, onIntent)
        if (uiState.offers.isNotEmpty()) {
            SectionLabel(tr("عروض Split", "Split deals"))
            SplitCard(gap = 0.dp, padding = 16.dp) {
                uiState.offers.forEachIndexed { i, o ->
                    if (i > 0) RowDivider()
                    Row(Modifier.fillMaxWidth().clickable { onIntent(NotificationsIntent.OfferClicked(o)) }.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconTile(AppIcon.Tag, AppColors.Action, AppColors.OnAction, size = 40.dp, iconSize = 20.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(tr("${o.title} في ${o.shopName}", "${o.title} at ${o.shopName}"), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(listOf(o.subtitle, (o.endsAtMs?.let { tr("لحد ", "Until ") + friendlyDate(it) } ?: "")).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
                        }
                    }
                }
            }
        }
        if (!uiState.isLoading && uiState.items.isEmpty() && uiState.offers.isEmpty()) {
            Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IconTile(AppIcon.Bell, AppColors.Mint, AppColors.OnMint, size = 56.dp, iconSize = 26.dp)
                Text(tr("مفيش إشعارات جديدة", "No new notifications"), style = MaterialTheme.typography.titleMedium)
                Text(tr("هنبلغك بحركة جروباتك والخصومات الجاية هنا", "Group activity and upcoming deals will show here"), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
}

@Composable
private fun Section(label: String, items: List<AppNotification>, now: Long, onIntent: (NotificationsIntent) -> Unit) {
    SectionLabel(label)
    SplitCard(gap = 0.dp, padding = 16.dp) {
        items.forEachIndexed { i, n ->
            if (i > 0) RowDivider()
            val (icon, colors) = when (n.kind) {
                NotificationKind.ExpenseAdded -> AppIcon.Receipt to (AppColors.Mint to AppColors.OnMint)
                NotificationKind.Settlement -> AppIcon.Check to (AppColors.Bg3 to AppColors.Text2)
                NotificationKind.DueSoon, NotificationKind.Reminder -> AppIcon.Bell to (AppColors.Peach to AppColors.OnPeach)
                NotificationKind.PaymentClaim -> AppIcon.Check to (AppColors.Action to AppColors.OnAction)
                NotificationKind.PaymentRejected -> AppIcon.Alert to (AppColors.Peach to AppColors.OnPeach)
                NotificationKind.Announcement -> AppIcon.Sparkle to (AppColors.Action to AppColors.OnAction)
            }
            Row(
                Modifier.fillMaxWidth().clickable(enabled = n.groupId != null || n.route.isNotBlank()) { onIntent(NotificationsIntent.ItemClicked(n.groupId, n.route)) }.padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top,
            ) {
                IconTile(icon, colors.first, colors.second, size = 40.dp, iconSize = 20.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                    if (n.body.isNotBlank()) Text(n.body, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
                    Text(relative(n.createdAtMs, now), style = MaterialTheme.typography.labelSmall.copy(color = AppColors.Text2))
                }
                if (!n.read) Box(Modifier.padding(top = 6.dp).size(8.dp).clip(CircleShape).background(Color(0xFFC2462B)))
            }
        }
    }
}

/** "دلوقتي" / "من 5 دقايق" / "من ساعة" / "من 3 ساعات", else the day label. */
private fun relative(ms: Long, now: Long): String {
    val min = ((now - ms) / 60_000).coerceAtLeast(0)
    return when {
        min < 1 -> tr("دلوقتي", "Just now")
        min < 60 -> tr("من $min دقيقة", "${min}m ago")
        min < 120 -> tr("من ساعة", "1h ago")
        min < 24 * 60 -> tr("من ${min / 60} ساعات", "${min / 60}h ago")
        else -> dayLabel(ms, now)
    }
}
