package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.ConfirmDialog
import com.billsplitter.app.core.ui.DangerButton
import com.billsplitter.app.core.ui.EmptyState
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.InlineError
import com.billsplitter.app.core.ui.LoadingBlock
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptThemes
import org.koin.compose.viewmodel.koinViewModel

/** Figma R11: memories gallery + year recap. Lapsed Pro → locked cards blurred with a renew button. */
@Composable
fun MemoriesScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: MemoriesViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { viewModel.onIntent(MemoriesIntent.Refresh) }
    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            MemoriesUiEffect.Navigation.NavigateBack -> onNavigateBack()
            MemoriesUiEffect.Navigation.ToPro -> onNavigateToPro()
        }
    }
    MemoriesContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun MemoriesContent(uiState: MemoriesUiState, snackbar: SnackbarHostState, onIntent: (MemoriesIntent) -> Unit) {
    if (uiState.confirmDeleteId != null) {
        ConfirmDialog("مسح الذكرى؟", "الفاتورة دي هتتمسح من ذكرياتك.", "امسح", { onIntent(MemoriesIntent.DeleteConfirmed) }, { onIntent(MemoriesIntent.DeleteCancelled) }, danger = true)
    }
    StepScaffold(snackbar = snackbar, title = "ذكرياتي", subtitle = "فواتيرك الحلوة", onBack = { onIntent(MemoriesIntent.BackClicked) }) {
        when {
            uiState.isLoading && !uiState.loaded -> LoadingBlock()
            uiState.memories.isEmpty() -> EmptyState(AppIcon.Users, "مفيش ذكريات لسه", "احفظ فاتورتك من ستوديو الفاتورة وهتلاقيها هنا.")
            else -> {
                if (uiState.errorMessage != null) InlineError(uiState.errorMessage)
                if (uiState.recapYear != null && uiState.recapCount > 0) Hint("🎉 سنة ${uiState.recapYear}: حفظت ${uiState.recapCount} فاتورة حلوة.")
                if (!uiState.isPro && uiState.lockedCount > 0) {
                    Hint("عندك ${uiState.lockedCount} ذكرى محفوظة 🔒. جدّد Pro وهترجعلك كلها.")
                    GoldButton("جدّد Pro وارجّع ذكرياتك", { onIntent(MemoriesIntent.UpgradeClicked) }, Modifier.fillMaxWidth())
                }
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    uiState.memories.forEach { m ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (m.locked || m.data == null || m.theme == null) {
                                // Locked: placeholder card, blurred, no real content ever reaches the device.
                                ReceiptCard(
                                    ReceiptData(listOf(), "000", "ج.م"), ReceiptThemes.default, "", watermark = false,
                                    modifier = Modifier.blur(10.dp),
                                )
                            } else {
                                Text(m.title.orEmpty() + " · " + m.createdAt.take(10), style = MaterialTheme.typography.titleMedium)
                                ReceiptCard(m.data, m.theme, m.caption, watermark = m.style?.watermark ?: true, style = (m.style ?: ReceiptStyle.Default).copy(motion = com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion.None))
                                DangerButton("امسح", { onIntent(MemoriesIntent.DeleteClicked(m.id)) }, Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }
        }
    }
}
