/**
 * HomeScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.home.presentation

import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.PersonRow
import com.billsplitter.app.core.ui.HeroCard
import com.billsplitter.app.core.ui.LocalAccountBadge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextAlign
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.formatDateTime
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppTab
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.FeatureRow
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.StepScaffold
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    onNavigateToScan: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToGroups: () -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val snackbar = remember { SnackbarHostState() }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            HomeUiEffect.Navigation.ToScan -> onNavigateToScan()
            HomeUiEffect.Navigation.ToSettings -> onNavigateToSettings()
            HomeUiEffect.Navigation.ToGroups -> onNavigateToGroups()
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(uiState, snackbar, viewModel::onIntent)
}

/** Canvas "Split — New Identity" › Home / Home first time: greeting, forest scan hero, recent bills or "how it works". */
@Composable
private fun HomeContent(uiState: HomeUiState, snackbar: SnackbarHostState, onIntent: (HomeIntent) -> Unit) {
    val badge = LocalAccountBadge.current
    StepScaffold(snackbar = snackbar, title = tr("أهلاً بيك", "Welcome"), subtitle = badge.text, tab = AppTab.Home) {
        HeroCard {
            Text(tr("صوّر الفاتورة ونقسمها في ثواني", "Snap the receipt and we'll split it in seconds"), style = MaterialTheme.typography.titleLarge.copy(color = AppColors.OnHero))
            GoldButton(tr("صوّر فاتورة", "Scan a receipt"), { onIntent(HomeIntent.NewBillClicked) }, Modifier.fillMaxWidth())
            Text(
                tr("أدخل الأصناف يدوي", "Enter items manually"),
                style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Action),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable { onIntent(HomeIntent.ManualEntryClicked) }.padding(vertical = 6.dp),
            )
        }
        if (uiState.recent.isEmpty()) {
            Text(tr("إزاي بتشتغل؟", "How does it work?"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FeatureRow(AppIcon.Camera, tr("صوّر الفاتورة", "Snap the receipt"), tr("بنقرأ الأصناف والأسعار لوحدنا", "We read the items and prices for you"))
                FeatureRow(AppIcon.Users, tr("وزّع على صحابك", "Split with friends"), tr("وكل واحد يعرف حسابه", "and everyone knows their share"))
                FeatureRow(AppIcon.Receipt, tr("شوف حساب كل واحد", "See each person's share"), tr("شامل الخدمة والضريبة", "Including service and VAT"))
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("فواتيرك الأخيرة", "Your recent bills"), style = MaterialTheme.typography.titleMedium)
                Text(tr("الجروبات", "Groups"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2), modifier = Modifier.clickable { onIntent(HomeIntent.GroupsClicked) })
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                uiState.recent.forEach { e ->
                    PersonRow("🧾", 0, formatDateTime(e.createdAtMs), tr("${e.people.size} أشخاص · ${e.itemCount} أصناف", "${e.people.size} people · ${e.itemCount} items"), "${e.total.format2()} ${currencyLabel(e.currency)}")
                }
            }
        }
    }
}

@Preview
@Composable
private fun HomePreview() {
    AppTheme { HomeContent(HomeUiState(), remember { SnackbarHostState() }) {} }
}
