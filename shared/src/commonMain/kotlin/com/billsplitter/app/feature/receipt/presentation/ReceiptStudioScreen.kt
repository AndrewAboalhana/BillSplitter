package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.platform.PlatformShare
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.PersonChip
import com.billsplitter.app.core.ui.StepScaffold
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Figma R5 (customize v2): live preview + theme grid. Styles/motion (R6) and the PNG capture come in the next slices. */
@Composable
fun ReceiptStudioScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: ReceiptStudioViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val share = koinInject<PlatformShare>()

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ReceiptStudioUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ReceiptStudioUiEffect.Navigation.ToPro -> onNavigateToPro()
            is ReceiptStudioUiEffect.Ui.ShareText -> share.shareText(effect.text)
        }
    }

    ReceiptStudioContent(uiState, snackbar, viewModel::onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptStudioContent(uiState: ReceiptStudioUiState, snackbar: SnackbarHostState, onIntent: (ReceiptStudioIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar,
        title = "ستوديو الفاتورة",
        onBack = { onIntent(ReceiptStudioIntent.BackClicked) },
        bottomLabel = if (uiState.needsPro) "👑 افتح الثيم بـ Pro" else "شارك",
        onBottomClick = { onIntent(ReceiptStudioIntent.ShareClicked) },
    ) {
        ReceiptCard(uiState.data, uiState.theme, uiState.caption, watermark = !uiState.isPro)
        Text("الثيمات", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.themes.forEachIndexed { i, t ->
                PersonChip(
                    emoji = t.emojis.firstOrNull() ?: "🧾",
                    name = t.nameAr + if (t.pro && !uiState.isPro) " 🔒" else "",
                    colorIndex = i, selected = t.id == uiState.theme.id,
                    onClick = { onIntent(ReceiptStudioIntent.ThemeSelected(t.id)) },
                )
            }
        }
        LabeledField("جملة على الفاتورة (اختياري)") {
            AppField(uiState.caption, { onIntent(ReceiptStudioIntent.CaptionChanged(it)) }, "مثلاً: الغدا على أحمد المرة الجاية", Modifier.fillMaxWidth())
        }
        if (uiState.needsPro) Banner(BannerKind.Info, "جرّب الثيم براحتك. المشاركة بالثيمات المميزة من Pro.")
        if (!uiState.isPro) Banner(BannerKind.Info, "النسخة المجانية بتشارك بالثيم الأساسي وعليه علامة التطبيق.")
    }
}
