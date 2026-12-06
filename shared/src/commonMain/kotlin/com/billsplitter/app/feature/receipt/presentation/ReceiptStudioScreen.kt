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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import com.billsplitter.app.core.platform.toPngBytes
import kotlinx.coroutines.launch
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
import com.billsplitter.app.core.ui.SoftButton
import androidx.compose.ui.graphics.layer.toImageBitmap
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.feature.receipt.domain.model.ReceiptFont
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion
import com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/** Figma R5 (customize v2): live preview + theme grid. Styles/motion (R6) and the PNG capture come in the next slices. */
@Composable
fun ReceiptStudioScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPro: () -> Unit,
    onNavigateToMemories: () -> Unit,
    viewModel: ReceiptStudioViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val share = koinInject<PlatformShare>()
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ReceiptStudioUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ReceiptStudioUiEffect.Navigation.ToPro -> onNavigateToPro()
            ReceiptStudioUiEffect.Navigation.ToMemories -> onNavigateToMemories()
            is ReceiptStudioUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            is ReceiptStudioUiEffect.Ui.ShareText -> scope.launch {
                // Capture the visible card as a PNG; any failure falls back to the plain-text share.
                val png = runCatching { layer.toImageBitmap().toPngBytes() }.getOrNull()
                if (png != null) share.shareImage(png, effect.text) else share.shareText(effect.text)
            }
        }
    }

    ReceiptStudioContent(uiState, snackbar, layer, viewModel::onIntent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> StyleRow(title: String, options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o -> PersonChip(emoji = "", name = label(o), colorIndex = i, selected = o == selected, onClick = { onPick(o) }) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReceiptStudioContent(uiState: ReceiptStudioUiState, snackbar: SnackbarHostState, layer: GraphicsLayer, onIntent: (ReceiptStudioIntent) -> Unit) {
    StepScaffold(
        snackbar = snackbar,
        title = "ستوديو الفاتورة",
        onBack = { onIntent(ReceiptStudioIntent.BackClicked) },
        bottomLabel = if (uiState.needsPro) "👑 افتح الثيم بـ Pro" else "شارك",
        onBottomClick = { onIntent(ReceiptStudioIntent.ShareClicked) },
    ) {
        ReceiptCard(
            uiState.data, uiState.theme, uiState.caption, watermark = !uiState.isPro || uiState.style.watermark,
            style = uiState.style, playKey = uiState.playKey,
            modifier = Modifier.drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        )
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
        StyleRow("الخط", ReceiptFont.entries, uiState.style.font, { it.nameAr }) { onIntent(ReceiptStudioIntent.FontSelected(it)) }
        StyleRow("الخلفية", ReceiptBackground.entries, uiState.style.background, { it.nameAr }) { onIntent(ReceiptStudioIntent.BackgroundSelected(it)) }
        StyleRow("الورقة", ReceiptPaper.entries, uiState.style.paper, { it.nameAr }) { onIntent(ReceiptStudioIntent.PaperSelected(it)) }
        StyleRow("الختم", ReceiptStamp.entries, uiState.style.stamp, { it.nameAr }) { onIntent(ReceiptStudioIntent.StampSelected(it)) }
        StyleRow("الحركة", ReceiptMotion.entries, uiState.style.motion, { it.nameAr }) { onIntent(ReceiptStudioIntent.MotionSelected(it)) }
        if (uiState.style.motion != ReceiptMotion.None) SoftButton("▶ شغّل الحركة تاني", { onIntent(ReceiptStudioIntent.ReplayClicked) }, Modifier.fillMaxWidth())
        if (uiState.isPro) {
            StyleRow("علامة التطبيق", listOf(true, false), uiState.style.watermark, { if (it) "ظاهرة" else "مخفية" }) { onIntent(ReceiptStudioIntent.WatermarkToggled(it)) }
        }
        LabeledField("جملة على الفاتورة (اختياري)") {
            AppField(uiState.caption, { onIntent(ReceiptStudioIntent.CaptionChanged(it)) }, "مثلاً: الغدا على أحمد المرة الجاية", Modifier.fillMaxWidth())
        }
        SoftButton(if (uiState.isPro) "🖼 احفظ في ذكرياتي" else "🖼 احفظ في ذكرياتي (Pro)", { onIntent(ReceiptStudioIntent.SaveMemoryClicked) }, Modifier.fillMaxWidth())
        SoftButton("ذكرياتي", { onIntent(ReceiptStudioIntent.MemoriesClicked) }, Modifier.fillMaxWidth())
        if (uiState.needsPro) Banner(BannerKind.Info, "جرّب الثيم براحتك. المشاركة بالثيمات المميزة من Pro.")
        if (!uiState.isPro) Banner(BannerKind.Info, "النسخة المجانية بتشارك بالثيم الأساسي وعليه علامة التطبيق.")
    }
}
