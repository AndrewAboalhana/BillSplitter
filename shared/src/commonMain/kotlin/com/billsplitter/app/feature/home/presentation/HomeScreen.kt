package com.billsplitter.app.feature.home.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.ui.AppColors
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
import androidx.compose.ui.unit.dp
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppTheme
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
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("أهلاً", style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
            Text("نقسّم فاتورة النهارده؟", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 39.sp))
        }
        // Hero: one big call to action.
        val hero = RoundedCornerShape(30.dp)
        Column(
            Modifier.fillMaxWidth().clip(hero).background(AppColors.Hero).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(AppColors.Accent), contentAlignment = Alignment.Center) {
                Text("📷", fontSize = 26.sp)
            }
            Text("فاتورة جديدة", style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, color = AppColors.OnHero))
            Text("صوّر الفاتورة والباقي علينا", style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero.copy(alpha = 0.85f)))
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(18.dp)).background(AppColors.OnHero)
                    .clickable { onIntent(HomeIntent.NewBillClicked) },
                contentAlignment = Alignment.Center,
            ) { Text("صوّر", style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Hero)) }
        }
        HomeRow("أدخل الأصناف يدوي") { onIntent(HomeIntent.ManualEntryClicked) }
        HomeRow("👥  جروباتي") { onIntent(HomeIntent.GroupsClicked) }
        Hint("يشتغل مع أي فاتورة: مطعم، كافيه، أو أي تقسيمة. وللرحلات والشقق اعمل جروب وادعُ أصحابك.")
    }
}

@Composable
private fun HomeRow(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth().height(60.dp).clip(shape).background(AppColors.Card)
            .border(BorderStroke(1.dp, AppColors.Border), shape).clickable(onClick = onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium))
        Text("←", style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.Text2))
    }
}

@Preview
@Composable
private fun HomePreview() {
    AppTheme { HomeContent(remember { SnackbarHostState() }) {} }
}
