package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.GoldButton
import com.billsplitter.app.feature.receipt.domain.model.ThemeSwatches
import com.billsplitter.app.feature.receipt.domain.model.colorToHex
import com.billsplitter.app.feature.receipt.domain.model.parseHexColor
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
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.feature.receipt.domain.model.ReceiptFont
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion
import com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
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
private fun ThemeEditorCard(e: ThemeEditor, onIntent: (ReceiptStudioIntent) -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ثيم جديد", style = MaterialTheme.typography.titleMedium)
        LabeledField("اسم الثيم") { AppField(e.name, { onIntent(ReceiptStudioIntent.EditorName(it)) }, "مثلاً: ثيم الشلة", Modifier.fillMaxWidth()) }
        ColorPick("لون الورقة", e.paper, ThemeSwatches.paper) { onIntent(ReceiptStudioIntent.EditorPaper(it)) }
        ColorPick("لون الكتابة", e.ink, ThemeSwatches.ink) { onIntent(ReceiptStudioIntent.EditorInk(it)) }
        ColorPick("لون التمييز", e.accent, ThemeSwatches.accent) { onIntent(ReceiptStudioIntent.EditorAccent(it)) }
        LabeledField("إيموجي (بينهم مسافة)") { AppField(e.emojis, { onIntent(ReceiptStudioIntent.EditorEmojis(it)) }, "🎉 🍕", Modifier.fillMaxWidth()) }
        LabeledField("رسالة الختم") { AppField(e.stamp, { onIntent(ReceiptStudioIntent.EditorStamp(it)) }, "تم الدفع", Modifier.fillMaxWidth()) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftButton("إلغاء", { onIntent(ReceiptStudioIntent.EditorCancelled) }, Modifier.weight(1f))
            GoldButton("احفظ الثيم", { onIntent(ReceiptStudioIntent.EditorSaved) }, Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPick(title: String, current: Long, swatches: List<Long>, onPick: (Long) -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        swatches.forEach { c ->
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(c))
                    .border(if (c == current) 3.dp else 1.dp, if (c == current) AppColors.Gold else AppColors.Border, CircleShape)
                    .clickable { onPick(c) },
            )
        }
    }
    // Any color: type a hex code; the swatch row above shows the common ones.
    var hex by remember(current) { mutableStateOf(colorToHex(current)) }
    AppField(hex, { v -> hex = v; parseHexColor(v)?.let(onPick) }, "#RRGGBB", Modifier.fillMaxWidth())
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> StyleRow(title: String, options: List<T>, selected: T, label: (T) -> String, locked: (T) -> Boolean = { false }, onPick: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o -> PersonChip(emoji = "", name = label(o) + if (locked(o)) " 🔒" else "", colorIndex = i, selected = o == selected, onClick = { onPick(o) }) }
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
        SoftButton("➕ اعمل ثيم بألوانك" + if (uiState.isPro) "" else " (Pro)", { onIntent(ReceiptStudioIntent.NewThemeClicked) }, Modifier.fillMaxWidth())
        SoftButton("🎨 عدّل ألوان الثيم ده" + if (uiState.isPro) "" else " (Pro)", { onIntent(ReceiptStudioIntent.EditThemeClicked) }, Modifier.fillMaxWidth())
        if (uiState.theme.custom) com.billsplitter.app.core.ui.DangerButton("امسح الثيم ده", { onIntent(ReceiptStudioIntent.DeleteThemeClicked) }, Modifier.fillMaxWidth())
        uiState.editor?.let { ThemeEditorCard(it, onIntent) }
        StyleRow("الخط", ReceiptFont.entries, uiState.style.font, { it.nameAr }, { !uiState.isPro && ReceiptStyle.isProFont(it) }) { onIntent(ReceiptStudioIntent.FontSelected(it)) }
        StyleRow("الخلفية", ReceiptBackground.entries, uiState.style.background, { it.nameAr }, { !uiState.isPro && ReceiptStyle.isProBackground(it) }) { onIntent(ReceiptStudioIntent.BackgroundSelected(it)) }
        StyleRow("الورقة", ReceiptPaper.entries, uiState.style.paper, { it.nameAr }, { !uiState.isPro && ReceiptStyle.isProPaper(it) }) { onIntent(ReceiptStudioIntent.PaperSelected(it)) }
        StyleRow("الختم", ReceiptStamp.entries, uiState.style.stamp, { it.nameAr }, { !uiState.isPro && ReceiptStyle.isProStamp(it) }) { onIntent(ReceiptStudioIntent.StampSelected(it)) }
        StyleRow("الحركة", ReceiptMotion.entries, uiState.style.motion, { it.nameAr }, { !uiState.isPro && ReceiptStyle.isProMotion(it) }) { onIntent(ReceiptStudioIntent.MotionSelected(it)) }
        if (uiState.style.motion != ReceiptMotion.None) SoftButton("▶ شغّل الحركة تاني", { onIntent(ReceiptStudioIntent.ReplayClicked) }, Modifier.fillMaxWidth())
        if (uiState.isPro) {
            StyleRow("علامة التطبيق", listOf(true, false), uiState.style.watermark, { if (it) "ظاهرة" else "مخفية" }) { onIntent(ReceiptStudioIntent.WatermarkToggled(it)) }
        }
        LabeledField("رسالة الختم (بدل ${uiState.theme.stamp})") {
            AppField(uiState.style.stampText, { onIntent(ReceiptStudioIntent.StampTextChanged(it)) }, uiState.theme.stamp, Modifier.fillMaxWidth())
        }
        LabeledField("جملة على الفاتورة (اختياري)") {
            AppField(uiState.caption, { onIntent(ReceiptStudioIntent.CaptionChanged(it)) }, "مثلاً: الغدا على أحمد المرة الجاية", Modifier.fillMaxWidth())
        }
        SoftButton(if (uiState.isPro) "🖼 احفظ في ذكرياتي" else "🖼 احفظ في ذكرياتي (Pro)", { onIntent(ReceiptStudioIntent.SaveMemoryClicked) }, Modifier.fillMaxWidth())
        SoftButton("ذكرياتي", { onIntent(ReceiptStudioIntent.MemoriesClicked) }, Modifier.fillMaxWidth())
        if (uiState.needsPro) Banner(BannerKind.Info, "جرّب الثيم براحتك. المشاركة بالثيمات المميزة من Pro.")
        if (!uiState.isPro) Banner(BannerKind.Info, "مجاناً: الثيم الأساسي + جملة على الفاتورة + رسالة ختم من عندك + ورقة سادة أو سطور. الباقي في Pro 🔒")
    }
}
