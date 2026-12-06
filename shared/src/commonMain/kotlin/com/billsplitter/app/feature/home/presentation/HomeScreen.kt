package com.billsplitter.app.feature.home.presentation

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
import com.billsplitter.app.core.ui.TotalCard
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.formatDateTime
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppTab
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.FeatureRow
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.SoftButton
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

/**
 * Figma "AR/03 Home empty": greeting, EmptyState, primary action, "how it works" rows, TabBar.
 * The "with bills" variant (AR/04) needs bill history, which is not persisted yet (TASKS.md), so it is not built.
 */
@Composable
private fun HomeContent(uiState: HomeUiState, snackbar: SnackbarHostState, onIntent: (HomeIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, title = "أهلاً بيك", tab = AppTab.Home) {
        if (uiState.recent.isEmpty()) {
            EmptyState(AppIcon.Receipt, "لسه مفيش فواتير", "صوّر فاتورة وهنقسمها لك في ثواني.")
        } else {
            val last = uiState.recent.first()
            TotalCard("آخر فاتورة", "${last.total.format2()} ${currencyLabel(last.currency)}", "${last.people.size} أشخاص · ${last.itemCount} أصناف")
            Text("فواتيرك الأخيرة", style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Text2))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                uiState.recent.forEach { e ->
                    PersonRow("🧾", 0, formatDateTime(e.createdAtMs), "${e.people.size} أشخاص", "${e.total.format2()} ${currencyLabel(e.currency)}")
                }
            }
        }
        GoldButton("صوّر فاتورة", { onIntent(HomeIntent.NewBillClicked) }, Modifier.fillMaxWidth())
        if (uiState.recent.isEmpty()) SoftButton("أدخل الأصناف يدوي", { onIntent(HomeIntent.ManualEntryClicked) }, Modifier.fillMaxWidth())
        if (uiState.recent.isEmpty()) {
            Text("إزاي بتشتغل؟", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                FeatureRow(AppIcon.Camera, "صوّر الفاتورة", "بنقرأ الأصناف والأسعار لوحدنا")
                FeatureRow(AppIcon.Users, "وزّع على صحابك", "وكل واحد يعرف حسابه")
            }
        }
    }
}

@Preview
@Composable
private fun HomePreview() {
    AppTheme { HomeContent(HomeUiState(), remember { SnackbarHostState() }) {} }
}
