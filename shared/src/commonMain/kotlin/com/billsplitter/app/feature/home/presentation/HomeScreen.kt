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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppCard
import com.billsplitter.app.core.ui.AppLogo
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.StepScaffold
import androidx.compose.ui.tooling.preview.Preview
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

    HomeContent(snackbar, viewModel::onIntent)
}

@Composable
private fun HomeContent(snackbar: SnackbarHostState, onIntent: (HomeIntent) -> Unit) {
    StepScaffold(snackbar = snackbar, onSettings = { onIntent(HomeIntent.SettingsClicked) }) {
        AppCard {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppLogo(72.dp)
                Text("قسّم فاتورتك في ثواني", style = MaterialTheme.typography.titleLarge)
                Text(
                    "صوّر الفاتورة والـ AI يطلّع الأصناف،\nوانت وزّعها على الجماعة",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                )
                GoldButton("📸 فاتورة جديدة", { onIntent(HomeIntent.NewBillClicked) }, Modifier.fillMaxWidth())
                GhostButton("✏️ أدخل الأصناف يدوياً", { onIntent(HomeIntent.ManualEntryClicked) }, Modifier.fillMaxWidth())
                GhostButton("👥 جروباتي", { onIntent(HomeIntent.GroupsClicked) }, Modifier.fillMaxWidth())
            }
        }
        Hint("💡 يشتغل مع أي فاتورة — مطعم، كافيه، أو أي تقسيمة. وللرحلات والشقق اعمل جروب وادعُ أصحابك.")
    }
}

@Preview
@Composable
private fun HomePreview() {
    AppTheme { HomeContent(remember { SnackbarHostState() }) {} }
}
