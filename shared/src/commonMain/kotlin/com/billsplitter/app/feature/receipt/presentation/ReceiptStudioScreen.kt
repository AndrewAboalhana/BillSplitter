package com.billsplitter.app.feature.receipt.presentation

import com.billsplitter.app.core.i18n.tr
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
        Text(tr("ثيم جديد", "New theme"), style = MaterialTheme.typography.titleMedium)
        LabeledField(tr("اسم الثيم", "Theme name")) { AppField(e.name, { onIntent(ReceiptStudioIntent.EditorName(it)) }, tr("مثلاً: ثيم الشلة", "e.g. Squad theme"), Modifier.fillMaxWidth()) }
        ColorPick(tr("لون الورقة", "Paper color"), e.paper, ThemeSwatches.paper) { onIntent(ReceiptStudioIntent.EditorPaper(it)) }
        ColorPick(tr("لون الكتابة", "Text color"), e.ink, ThemeSwatches.ink) { onIntent(ReceiptStudioIntent.EditorInk(it)) }
        ColorPick(tr("لون التمييز", "Accent color"), e.accent, ThemeSwatches.accent) { onIntent(ReceiptStudioIntent.EditorAccent(it)) }
        LabeledField(tr("إيموجي (بينهم مسافة)", "Emoji (separated by spaces)")) { AppField(e.emojis, { onIntent(ReceiptStudioIntent.EditorEmojis(it)) }, "🎉 🍕", Modifier.fillMaxWidth()) }
        LabeledField(tr("رسالة الختم", "Stamp text")) { AppField(e.stamp, { onIntent(ReceiptStudioIntent.EditorStamp(it)) }, tr("تم الدفع", "PAID"), Modifier.fillMaxWidth()) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SoftButton(tr("إلغاء", "Cancel"), { onIntent(ReceiptStudioIntent.EditorCancelled) }, Modifier.weight(1f))
            GoldButton(tr("احفظ الثيم", "Save theme"), { onIntent(ReceiptStudioIntent.EditorSaved) }, Modifier.weight(1f))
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
        title = tr("ستوديو الفاتورة", "Receipt Studio"),
        onBack = { onIntent(ReceiptStudioIntent.BackClicked) },
        bottomLabel = if (uiState.needsPro) tr("👑 افتح الثيم بـ Pro", "👑 Unlock theme with Pro") else tr("شارك", "Share"),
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
        Text(tr("الثيمات", "Themes"), style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.themes.forEachIndexed { i, t ->
                PersonChip(
                    emoji = t.emojis.firstOrNull() ?: "🧾",
                    name = t.label + if (t.pro && !uiState.isPro) " 🔒" else "",
                    colorIndex = i, selected = t.id == uiState.theme.id,
                    onClick = { onIntent(ReceiptStudioIntent.ThemeSelected(t.id)) },
                )
            }
        }
        SoftButton(tr("➕ اعمل ثيم بألوانك", "➕ Make a theme with your colors") + if (uiState.isPro) "" else " (Pro)", { onIntent(ReceiptStudioIntent.NewThemeClicked) }, Modifier.fillMaxWidth())
        SoftButton(tr("🎨 عدّل ألوان الثيم ده", "🎨 Edit this theme's colors") + if (uiState.isPro) "" else " (Pro)", { onIntent(ReceiptStudioIntent.EditThemeClicked) }, Modifier.fillMaxWidth())
        if (uiState.theme.custom) com.billsplitter.app.core.ui.DangerButton(tr("امسح الثيم ده", "Delete this theme"), { onIntent(ReceiptStudioIntent.DeleteThemeClicked) }, Modifier.fillMaxWidth())
        uiState.editor?.let { ThemeEditorCard(it, onIntent) }
        StyleRow(tr("الخط", "Font"), ReceiptFont.entries, uiState.style.font, { it.label }, { !uiState.isPro && ReceiptStyle.isProFont(it) }) { onIntent(ReceiptStudioIntent.FontSelected(it)) }
        StyleRow(tr("الخلفية", "Background"), ReceiptBackground.entries, uiState.style.background, { it.label }, { !uiState.isPro && ReceiptStyle.isProBackground(it) }) { onIntent(ReceiptStudioIntent.BackgroundSelected(it)) }
        StyleRow(tr("الورقة", "Paper"), ReceiptPaper.entries, uiState.style.paper, { it.label }, { !uiState.isPro && ReceiptStyle.isProPaper(it) }) { onIntent(ReceiptStudioIntent.PaperSelected(it)) }
        StyleRow(tr("الختم", "Stamp"), ReceiptStamp.entries, uiState.style.stamp, { it.label }, { !uiState.isPro && ReceiptStyle.isProStamp(it) }) { onIntent(ReceiptStudioIntent.StampSelected(it)) }
        StyleRow(tr("الحركة", "Animation"), ReceiptMotion.entries, uiState.style.motion, { it.label }, { !uiState.isPro && ReceiptStyle.isProMotion(it) }) { onIntent(ReceiptStudioIntent.MotionSelected(it)) }
        if (uiState.style.motion != ReceiptMotion.None) SoftButton(tr("▶ شغّل الحركة تاني", "▶ Replay animation"), { onIntent(ReceiptStudioIntent.ReplayClicked) }, Modifier.fillMaxWidth())
        if (uiState.isPro) {
            StyleRow(tr("علامة التطبيق", "App mark"), listOf(true, false), uiState.style.watermark, { if (it) tr("ظاهرة", "Visible") else tr("مخفية", "Hidden") }) { onIntent(ReceiptStudioIntent.WatermarkToggled(it)) }
        }
        LabeledField(tr("رسالة الختم (بدل ${uiState.theme.stampLabel})", "Stamp text (instead of ${uiState.theme.stampLabel})")) {
            AppField(uiState.style.stampText, { onIntent(ReceiptStudioIntent.StampTextChanged(it)) }, uiState.theme.stampLabel, Modifier.fillMaxWidth())
        }
        LabeledField(tr("جملة على الفاتورة (اختياري)", "Note on the receipt (optional)")) {
            AppField(uiState.caption, { onIntent(ReceiptStudioIntent.CaptionChanged(it)) }, tr("مثلاً: الغدا على أحمد المرة الجاية", "e.g. Lunch is on Ahmed next time"), Modifier.fillMaxWidth())
        }
        SoftButton(if (uiState.isPro) tr("🖼 احفظ في ذكرياتي", "🖼 Save to my memories") else tr("🖼 احفظ في ذكرياتي (Pro)", "🖼 Save to my memories (Pro)"), { onIntent(ReceiptStudioIntent.SaveMemoryClicked) }, Modifier.fillMaxWidth())
        SoftButton(tr("ذكرياتي", "My memories"), { onIntent(ReceiptStudioIntent.MemoriesClicked) }, Modifier.fillMaxWidth())
        if (uiState.needsPro) Banner(BannerKind.Info, tr("جرّب الثيم براحتك. المشاركة بالثيمات المميزة من Pro.", "Try themes freely. Sharing premium themes needs Pro."))
        if (!uiState.isPro) Banner(BannerKind.Info, tr("مجاناً: الثيم الأساسي + جملة على الفاتورة + رسالة ختم من عندك + ورقة سادة أو سطور. الباقي في Pro 🔒", "Free: basic theme + a note on the receipt + your own stamp text + plain or lined paper. The rest is in Pro 🔒"))
    }
}
