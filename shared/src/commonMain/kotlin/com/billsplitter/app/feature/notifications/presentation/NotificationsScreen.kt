/**
 * NotificationsScreen — opened from the Home bell (canvas "Split — New Identity" › Notifications).
 *
 * Layout (RTL):
 * 1. Top bar: back circle + title "الإشعارات".
 * 2. "قريباً مع Split" label, then one white card listing each offer: lime tag tile, "headline في shop",
 *    subtitle, and "من <date>" caption; rows separated by hairlines.
 * 3. Empty state (no offers / offline): bell tile + "مفيش إشعارات جديدة" and a muted hint.
 * Group activity rows (new expense, settle reminders) from the canvas arrive with push notifications (BACKLOG).
 *
 * State: [NotificationsUiState]; actions: [NotificationsIntent]; navigation: [NotificationsUiEffect].
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.notifications.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.IconTile
import com.billsplitter.app.core.ui.ListRow
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.friendlyDate
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NotificationsScreen(
    onNavigateBack: () -> Unit,
    viewModel: NotificationsViewModel = koinViewModel(),
) {
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            NotificationsUiEffect.Navigation.Back -> onNavigateBack()
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    NotificationsContent(uiState, viewModel::onIntent)
}

@Composable
private fun NotificationsContent(uiState: NotificationsUiState, onIntent: (NotificationsIntent) -> Unit) {
    val snackbar = remember { SnackbarHostState() }
    StepScaffold(snackbar = snackbar, title = tr("الإشعارات", "Notifications"), topBack = { onIntent(NotificationsIntent.BackClicked) }) {
        if (uiState.offers.isNotEmpty()) {
            Text(tr("قريباً مع Split", "Coming soon with Split"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text2))
            SplitCard(gap = 0.dp) {
                uiState.offers.forEachIndexed { i, o ->
                    if (i > 0) RowDivider()
                    ListRow(
                        title = tr("${o.title} في ${o.shopName}", "${o.title} at ${o.shopName}"),
                        caption = listOf(o.subtitle, tr("من ", "From ") + friendlyDate(o.startsAtMs)).filter { it.isNotBlank() }.joinToString(" · "),
                        leading = { IconTile(AppIcon.Tag, AppColors.Action, AppColors.OnAction, size = 40.dp, iconSize = 20.dp) },
                    )
                }
            }
        } else if (!uiState.isLoading) {
            Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IconTile(AppIcon.Bell, AppColors.Mint, AppColors.OnMint, size = 56.dp, iconSize = 26.dp)
                Text(tr("مفيش إشعارات جديدة", "No new notifications"), style = MaterialTheme.typography.titleMedium)
                Text(tr("هنبلغك بالخصومات الجاية وحركة جروباتك هنا", "Upcoming deals and group activity will show here"), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
