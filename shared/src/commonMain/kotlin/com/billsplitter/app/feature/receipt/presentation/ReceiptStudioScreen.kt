/**
 * ReceiptStudioScreen — Receipt Studio on the Split identity. Four canvas artboards, one screen (pages in state):
 *
 * - "استوديو الفاتورة" (Main): top back + forest share circle (lime icon); forest radial stage holding the live
 *   [ReceiptCard] tilted −2° with a drop shadow (also the PNG capture target); "الثيمات" + "كل الثيمات (N)" link;
 *   four 62dp theme tiles (selected = 2.5dp forest border; Pro ones get a lime "Pro" dot when free); lime chip
 *   "خصّص أكتر"; caption field; lime "احفظ في ذكرياتي" pill (Pro) + "ذكرياتي" link.
 * - "ثيمات الفاتورة" (Themes): filter chips (الكل / بتوعي), 3-column tiles (96dp paper swatch with faint lines and the
 *   tilted stamp text; lime "Pro" badge on locked ones) + a "ثيم جديد" tile.
 * - "خصّص الفاتورة" (Customize): preview + chip rows — الخط, الورق, الختم, الأنيميشن (selected = forest/lime,
 *   locked = lock icon) + stamp text, app-mark toggle (Pro), replay.
 * - Extras (canvas "الختم والإضافات" + "الورق والخلفية"): background "صورتك" (gallery photo, device-only), "توقيعك"
 *   (finger signature pad page), "QR إنستاباي" (saved address → QR block), "ستيكرز" (grid page, max 4), and the
 *   "فوانيس" animation (swinging lanterns) in the animation row. All Pro.
 * - "ثيم جديد" (editor): preview tile, name, paper / text / accent swatches (+ hex), emoji + stamp fields, save.
 *
 * Free users can try everything; sharing a Pro look routes to the paywall (bottom pill label changes).
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.billsplitter.app.core.platform.compressToJpeg
import com.billsplitter.app.feature.receipt.domain.model.Signature
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.decodeToImageBitmap
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.platform.PlatformBackHandler
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.ChipKind
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.StatusChip
import com.billsplitter.app.core.ui.StripKind
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme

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
import com.billsplitter.app.core.ui.LabeledField
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.feature.receipt.domain.model.ReceiptFont
import com.billsplitter.app.feature.receipt.domain.model.ReceiptMotion
import com.billsplitter.app.feature.receipt.domain.model.ReceiptPaper
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStamp
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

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
    // "صورتك": gallery → compressed off the main thread → state (device only).
    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        if (file != null) scope.launch {
            val bytes = withContext(Dispatchers.Default) { runCatching { compressToJpeg(file.readBytes(), maxSide = 1280, quality = 85) }.getOrNull() }
            if (bytes != null) viewModel.onIntent(ReceiptStudioIntent.PhotoPicked(bytes))
        }
    }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ReceiptStudioUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ReceiptStudioUiEffect.Navigation.ToPro -> onNavigateToPro()
            ReceiptStudioUiEffect.Navigation.ToMemories -> onNavigateToMemories()
            is ReceiptStudioUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            ReceiptStudioUiEffect.Ui.PickPhoto -> photoPicker.launch()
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


@Composable
private fun ReceiptStudioContent(uiState: ReceiptStudioUiState, snackbar: SnackbarHostState, layer: GraphicsLayer, onIntent: (ReceiptStudioIntent) -> Unit) {
    PlatformBackHandler(enabled = uiState.editor != null || uiState.page != StudioPage.Main) { onIntent(ReceiptStudioIntent.BackClicked) }
    val editor = uiState.editor
    val photo = remember(uiState.photo) { uiState.photo?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
    val title = when {
        editor != null -> tr("ثيم جديد", "New theme")
        uiState.page == StudioPage.Themes -> tr("ثيمات الفاتورة", "Receipt themes")
        uiState.page == StudioPage.Customize -> tr("خصّص الفاتورة", "Customize receipt")
        uiState.page == StudioPage.Signature -> tr("توقيعك", "Your signature")
        uiState.page == StudioPage.Stickers -> tr("ستيكرز", "Stickers")
        else -> tr("استوديو الفاتورة", "Receipt Studio")
    }
    StepScaffold(
        snackbar = snackbar,
        title = title,
        topBack = { onIntent(ReceiptStudioIntent.BackClicked) },
        topAction = if (editor == null) ({ ShareCircle { onIntent(ReceiptStudioIntent.ShareClicked) } }) else null,
        bottomLabel = when {
            editor != null -> tr("احفظ الثيم", "Save theme")
            uiState.page == StudioPage.Themes || uiState.page == StudioPage.Signature -> null
            uiState.page == StudioPage.Stickers -> tr("تمام", "Done")
            uiState.needsPro -> tr("افتح الشكل ده بـ Pro", "Unlock this look with Pro")
            else -> tr("شارك الفاتورة", "Share receipt")
        },
        onBottomClick = {
            onIntent(
                when {
                    editor != null -> ReceiptStudioIntent.EditorSaved
                    uiState.page == StudioPage.Stickers -> ReceiptStudioIntent.PageOpened(StudioPage.Customize)
                    else -> ReceiptStudioIntent.ShareClicked
                },
            )
        },
    ) {
        when {
            editor != null -> EditorPage(editor, onIntent)
            uiState.page == StudioPage.Themes -> ThemesPage(uiState, onIntent)
            uiState.page == StudioPage.Signature -> SignaturePad(uiState.style.signature, uiState.theme) { onIntent(ReceiptStudioIntent.SignatureSaved(it)) }
            uiState.page == StudioPage.Stickers -> { Stage(uiState, layer, photo); StickersPage(uiState, onIntent) }
            else -> {
                Stage(uiState, layer, photo)
                if (uiState.page == StudioPage.Customize) CustomizePage(uiState, onIntent) else MainPage(uiState, onIntent)
            }
        }
    }
}

/** 44dp forest circle with the lime share icon (canvas top-bar action). */
@Composable
private fun ShareCircle(onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).background(AppColors.Hero).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        AppIconView(AppIcon.Share, size = 20.dp, tint = AppColors.Action)
    }
}

/**
 * The stage (Instagram-story style, 4:5) — this whole box is what gets shared as the PNG.
 * - Background: forest radial (none), theme-tinted gradient (calm / bold), or the user's photo full-bleed.
 * - The receipt auto-fits the stage (no scrolling); in photo mode it can be pinched, dragged and rotated freely
 *   ("قرّب وبعّد بصوابعك" hint + reset), so the picture shows around it. The hint/reset are outside the capture.
 */
@Composable
private fun Stage(uiState: ReceiptStudioUiState, layer: GraphicsLayer, photo: ImageBitmap?) {
    val st = uiState.style
    val photoMode = st.background == ReceiptBackground.Photo && photo != null
    val accent = Color(uiState.theme.accent)
    var userScale by remember(photoMode) { mutableStateOf(0.6f) }
    var offset by remember(photoMode) { mutableStateOf(Offset.Zero) }
    var rotation by remember(photoMode) { mutableStateOf(if (photoMode) -5f else -2f) }
    val transform = rememberTransformableState { zoom, pan, rot ->
        userScale = (userScale * zoom).coerceIn(0.28f, 1.3f); offset += pan; rotation += rot
    }
    var cardH by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(28.dp))
            .let { if (photoMode) it.transformable(transform) else it },
    ) {
        val stageH = with(density) { maxHeight.toPx() }
        val stageW = with(density) { maxWidth.toPx() }
        val cardW = with(density) { 270.dp.toPx() }
        val fit = if (cardH > 0) minOf(stageH * 0.9f / cardH, stageW * 0.86f / cardW, 1.15f) else 1f
        val scale = if (photoMode) userScale else fit
        Box(
            Modifier.matchParentSize().drawWithContent {
                layer.record { this@drawWithContent.drawContent() }
                drawLayer(layer)
            },
        ) {
            when {
                photoMode -> Image(photo!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                st.background == ReceiptBackground.Soft || st.background == ReceiptBackground.Photo ->
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color(uiState.theme.paper)))))
                st.background == ReceiptBackground.Bold ->
                    Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(accent, Color.Black.copy(alpha = 0.85f).compositeOver(accent)), center = Offset(stageW * 0.7f, stageH * 0.2f), radius = stageH)))
                else -> Box(
                    Modifier.matchParentSize().background(Brush.radialGradient(listOf(AppColors.Accent, AppColors.Hero), center = Offset(stageW * 0.7f, stageH * 0.2f), radius = stageH * 0.75f)),
                ) {
                    // Soft decoration discs, like the canvas stage.
                    Box(Modifier.size(160.dp).offset((-40).dp, (-30).dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)))
                    Box(Modifier.align(Alignment.BottomEnd).size(120.dp).offset(30.dp, 30.dp).clip(CircleShape).background(AppColors.Action.copy(alpha = 0.10f)))
                }
            }
            ReceiptCard(
                uiState.data, uiState.theme, uiState.caption, watermark = !uiState.isPro || st.watermark,
                style = st, playKey = uiState.playKey,
                modifier = Modifier.align(Alignment.Center).requiredWidth(270.dp).wrapContentHeight(unbounded = true)
                    .onSizeChanged { cardH = it.height }
                    .graphicsLayer {
                        scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y; rotationZ = rotation
                        shadowElevation = 28.dp.toPx(); shape = TornPaperShape(7.dp.toPx()); clip = false
                    },
            )
        }
        if (photoMode) {
            Row(
                Modifier.align(Alignment.TopCenter).padding(top = 10.dp).clip(RoundedCornerShape(999.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("قرّب وبعّد وحرّك الفاتورة بصوابعك", "Pinch, drag and rotate the receipt"), style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 11.sp))
            }
            Box(
                Modifier.align(Alignment.BottomStart).padding(10.dp).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    .clickable { userScale = 0.6f; offset = Offset.Zero; rotation = -5f },
                contentAlignment = Alignment.Center,
            ) { AppIconView(AppIcon.Close, size = 16.dp, tint = Color.White) }
        }
    }
}

/** One Instagram-story-like tool: 54dp round button (emoji glyph), label, lime ring when active, Pro dot when free. */
@Composable
private fun Tool(glyph: String, label: String, active: Boolean, locked: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(64.dp).clickable(onClick = onClick)) {
        Box {
            Box(
                Modifier.size(54.dp).clip(CircleShape).background(if (active) AppColors.Hero else AppColors.Card)
                    .border(if (active) 2.5.dp else 1.5.dp, if (active) AppColors.Action else AppColors.Border, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Text(glyph, fontSize = 22.sp, color = if (active) AppColors.Action else AppColors.Text, fontWeight = FontWeight.Bold) }
            if (locked) Box(Modifier.align(Alignment.TopEnd).size(14.dp).clip(CircleShape).background(AppColors.Action).border(2.dp, AppColors.Bg, CircleShape))
        }
        Text(label, maxLines = 1, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium))
    }
}

@Composable
private fun MainPage(uiState: ReceiptStudioUiState, onIntent: (ReceiptStudioIntent) -> Unit) {
    val st = uiState.style
    val free = !uiState.isPro
    // Tools strip (scrolls): everything one tap away.
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Tool("🖼", tr("صورتك", "Photo"), st.background == ReceiptBackground.Photo, free) {
            onIntent(if (st.background == ReceiptBackground.Photo) ReceiptStudioIntent.ChangePhotoClicked else ReceiptStudioIntent.BackgroundSelected(ReceiptBackground.Photo))
        }
        Tool("✍️", tr("توقيعك", "Sign"), st.signature.isNotEmpty, free) { onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Signature)) }
        Tool("✨", tr("ستيكرز", "Stickers"), st.stickers.isNotEmpty(), free) { onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Stickers)) }
        Tool("🏮", tr("فوانيس", "Lanterns"), st.motion == ReceiptMotion.Lanterns, free) {
            onIntent(ReceiptStudioIntent.MotionSelected(if (st.motion == ReceiptMotion.Lanterns) ReceiptMotion.None else ReceiptMotion.Lanterns))
        }
        Tool("▦", tr("إنستاباي", "InstaPay"), st.instapayQr, free) { onIntent(ReceiptStudioIntent.InstapayToggled) }
        Tool("Aa", tr("خصّص", "Style"), false, false) { onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Customize)) }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("الثيمات", "Themes"), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.weight(1f))
        Text(
            tr("كل الثيمات (${uiState.themes.size})", "All themes (${uiState.themes.size})"),
            style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Themes)) }.padding(4.dp),
        )
    }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        uiState.themes.forEach { t -> ThemeSquare(t, t.id == uiState.theme.id, t.pro && free) { onIntent(ReceiptStudioIntent.ThemeSelected(t.id)) } }
    }
    LabeledField(tr("جملة على الفاتورة (اختياري)", "Note on the receipt (optional)")) {
        AppField(uiState.caption, { onIntent(ReceiptStudioIntent.CaptionChanged(it)) }, tr("مثلاً: الغدا الجاي على كريم 🙌", "e.g. Next lunch is on Karim 🙌"), Modifier.fillMaxWidth())
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("ذكرياتي", "Memories"), { onIntent(ReceiptStudioIntent.MemoriesClicked) }, Modifier.weight(1f).height(54.dp), style = PillStyle.Ghost)
        PillButton(tr("احفظها", "Save it") + if (free) " (Pro)" else "", { onIntent(ReceiptStudioIntent.SaveMemoryClicked) }, Modifier.weight(1f).height(54.dp), style = PillStyle.Forest, icon = AppIcon.Image)
    }
    if (uiState.needsPro) InfoStrip(tr("بتجرّب حاجات Pro — المشاركة بيها محتاجة اشتراك.", "You're trying Pro looks — sharing them needs a subscription."), StripKind.Info)
}

/** 62dp theme square with "ق" in the theme ink; selected = thick forest border; locked = lime corner dot. */
@Composable
private fun ThemeSquare(t: ReceiptTheme, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).background(Color(t.paper))
                .border(if (selected) 2.5.dp else 1.5.dp, if (selected) AppColors.Hero else AppColors.Border, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("ق", style = MaterialTheme.typography.titleMedium.copy(color = Color(t.ink), fontWeight = FontWeight.Bold))
            if (locked) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(10.dp).clip(CircleShape).background(AppColors.Action).border(1.5.dp, AppColors.Hero, CircleShape))
        }
        Text(t.label, maxLines = 1, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemesPage(uiState: ReceiptStudioUiState, onIntent: (ReceiptStudioIntent) -> Unit) {
    var mine by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(tr("الكل", "All"), !mine) { mine = false }
        FilterChip(tr("بتوعي", "Mine"), mine) { mine = true }
    }
    val list = if (mine) uiState.themes.filter { it.custom } else uiState.themes
    val cells: List<ReceiptTheme?> = list + listOf(null) // null = "new theme" tile
    cells.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { t ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (t == null) {
                        Box(
                            Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(16.dp)).background(AppColors.Card)
                                .border(1.5.dp, AppColors.Border, RoundedCornerShape(16.dp)).clickable { onIntent(ReceiptStudioIntent.NewThemeClicked) },
                            contentAlignment = Alignment.Center,
                        ) { AppIconView(AppIcon.Plus, size = 24.dp, tint = AppColors.Text2) }
                        Text(tr("ثيم جديد", "New theme"), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium))
                    } else {
                        ThemeTile(t, t.id == uiState.theme.id, t.pro && !uiState.isPro) {
                            onIntent(ReceiptStudioIntent.ThemeSelected(t.id)); onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Main))
                        }
                        Text(t.label, maxLines = 1, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium))
                    }
                }
            }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
    if (uiState.theme.custom) PillButton(tr("امسح الثيم ده", "Delete this theme"), { onIntent(ReceiptStudioIntent.DeleteThemeClicked) }, Modifier.fillMaxWidth(), style = PillStyle.Danger)
}

@Composable
private fun FilterChip(text: String, selected: Boolean, onClick: () -> Unit) {
    StatusChip(text, if (selected) ChipKind.Lime else ChipKind.Neutral, Modifier.clip(RoundedCornerShape(999.dp)).clickable(onClick = onClick))
}

/** 96dp paper swatch: two faint ink lines and the theme stamp tilted −8°; lime "Pro" badge on locked ones. */
@Composable
private fun ThemeTile(t: ReceiptTheme, selected: Boolean, locked: Boolean, onClick: () -> Unit) {
    val ink = Color(t.ink)
    Box(Modifier.fillMaxWidth().height(96.dp)) {
        Column(
            Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Color(t.paper))
                .border(if (selected) 3.dp else 1.dp, if (selected) AppColors.Hero else AppColors.Border, RoundedCornerShape(16.dp))
                .clickable(onClick = onClick).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.fillMaxWidth(0.8f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = 0.18f)))
            Box(Modifier.fillMaxWidth(0.55f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(ink.copy(alpha = 0.18f)))
            Spacer(Modifier.weight(1f))
            Text(
                t.stampLabel, maxLines = 1,
                modifier = Modifier.rotate(-8f).border(1.5.dp, ink, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelSmall.copy(color = ink, fontSize = 9.sp, fontWeight = FontWeight.Bold),
            )
        }
        if (locked) StatusChip("Pro", ChipKind.Lime, Modifier.align(Alignment.TopStart).offset(x = (-4).dp, y = (-8).dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(title: String, options: List<T>, selected: T, label: (T) -> String, locked: (T) -> Boolean = { false }, onPick: (T) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(title, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { o ->
                val sel = o == selected
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(if (sel) AppColors.Hero else AppColors.Card)
                        .border(1.5.dp, if (sel) AppColors.Hero else AppColors.Border, RoundedCornerShape(999.dp))
                        .clickable { onPick(o) }.padding(horizontal = 13.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label(o), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = if (sel) AppColors.Action else AppColors.Text, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium))
                    if (locked(o)) AppIconView(AppIcon.Sparkle, size = 12.dp, tint = if (sel) AppColors.Action else AppColors.Text2)
                }
            }
        }
    }
}

@Composable
private fun CustomizePage(uiState: ReceiptStudioUiState, onIntent: (ReceiptStudioIntent) -> Unit) {
    val free = !uiState.isPro
    ChipRow(tr("الخط", "Font"), ReceiptFont.entries, uiState.style.font, { it.label }, { free && ReceiptStyle.isProFont(it) }) { onIntent(ReceiptStudioIntent.FontSelected(it)) }
    ChipRow(tr("الورق", "Paper"), ReceiptPaper.entries, uiState.style.paper, { it.label }, { free && ReceiptStyle.isProPaper(it) }) { onIntent(ReceiptStudioIntent.PaperSelected(it)) }
    ChipRow(tr("الخلفية", "Background"), ReceiptBackground.entries, uiState.style.background, { it.label }, { free && ReceiptStyle.isProBackground(it) }) { onIntent(ReceiptStudioIntent.BackgroundSelected(it)) }
    if (uiState.style.background == ReceiptBackground.Photo && uiState.photo != null) {
        TextLink(tr("غيّر الصورة", "Change photo"), { onIntent(ReceiptStudioIntent.ChangePhotoClicked) }, color = AppColors.Accent)
        Text(tr("الصورة بتفضل على موبايلك بس — مش بتترفع ولا بتتحفظ في ذكرياتي.", "The photo stays on your phone — it isn't uploaded or saved to memories."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 12.sp))
    }
    ChipRow(tr("الختم", "Stamp"), ReceiptStamp.entries, uiState.style.stamp, { it.label }, { free && ReceiptStyle.isProStamp(it) }) { onIntent(ReceiptStudioIntent.StampSelected(it)) }
    ExtrasRow(uiState, onIntent)
    ChipRow(tr("الأنيميشن", "Animation"), ReceiptMotion.entries, uiState.style.motion, { it.label }, { free && ReceiptStyle.isProMotion(it) }) { onIntent(ReceiptStudioIntent.MotionSelected(it)) }
    if (uiState.style.motion != ReceiptMotion.None) TextLink(tr("شغّل الأنيميشن تاني", "Replay animation"), { onIntent(ReceiptStudioIntent.ReplayClicked) })
    if (uiState.isPro) ChipRow(tr("علامة التطبيق", "App mark"), listOf(true, false), uiState.style.watermark, { if (it) tr("ظاهرة", "Visible") else tr("مخفية", "Hidden") }) { onIntent(ReceiptStudioIntent.WatermarkToggled(it)) }
    LabeledField(tr("نص الختم (بدل ${uiState.theme.stampLabel})", "Stamp text (instead of ${uiState.theme.stampLabel})")) {
        AppField(uiState.style.stampText, { onIntent(ReceiptStudioIntent.StampTextChanged(it)) }, uiState.theme.stampLabel, Modifier.fillMaxWidth())
    }
    TextLink(tr("عدّل ألوان الثيم ده", "Edit this theme's colors") + if (uiState.isPro) "" else " (Pro)", { onIntent(ReceiptStudioIntent.EditThemeClicked) })
    if (free) InfoStrip(tr("مجاناً: الثيم الأساسي، جملة وختم من عندك، ورق سادة أو سطور. الباقي في Pro.", "Free: the basic theme, your own note and stamp, plain or lined paper. The rest is Pro."), StripKind.Info)
}

/** Canvas "ثيم جديد": live mini preview, name, three colour pickers, emoji + stamp side by side. */
@Composable
private fun EditorPage(e: ThemeEditor, onIntent: (ReceiptStudioIntent) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(e.paper)).border(1.dp, AppColors.Border, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(e.name.ifBlank { tr("ثيم جديد", "New theme") } + " " + e.emojis.split(" ").firstOrNull().orEmpty(), style = MaterialTheme.typography.titleSmall.copy(color = Color(e.ink), fontWeight = FontWeight.Bold))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(e.ink).copy(alpha = 0.2f)))
        Text(tr("كريم ٢٩٦", "Karim 296"), style = MaterialTheme.typography.bodySmall.copy(color = Color(e.ink)))
        Text(tr("سارة ٩٢", "Sara 92"), style = MaterialTheme.typography.bodySmall.copy(color = Color(e.ink)))
        Text(
            e.stamp.ifBlank { tr("خالصين", "PAID") },
            modifier = Modifier.rotate(-8f).border(2.dp, Color(e.accent), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelLarge.copy(color = Color(e.accent), fontWeight = FontWeight.Bold),
        )
    }
    LabeledField(tr("اسم الثيم", "Theme name")) { AppField(e.name, { onIntent(ReceiptStudioIntent.EditorName(it)) }, tr("مثلاً: ثيم الشلة", "e.g. Squad theme"), Modifier.fillMaxWidth()) }
    ColorPick(tr("لون الورق", "Paper color"), e.paper, ThemeSwatches.paper) { onIntent(ReceiptStudioIntent.EditorPaper(it)) }
    ColorPick(tr("لون الكلام", "Text color"), e.ink, ThemeSwatches.ink) { onIntent(ReceiptStudioIntent.EditorInk(it)) }
    ColorPick(tr("لون مميز", "Accent color"), e.accent, ThemeSwatches.accent) { onIntent(ReceiptStudioIntent.EditorAccent(it)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LabeledField(tr("إيموجي", "Emoji"), Modifier.weight(1f)) { AppField(e.emojis, { onIntent(ReceiptStudioIntent.EditorEmojis(it)) }, "🌴 🍕 🎉", Modifier.fillMaxWidth()) }
        LabeledField(tr("نص الختم", "Stamp text"), Modifier.weight(1f)) { AppField(e.stamp, { onIntent(ReceiptStudioIntent.EditorStamp(it)) }, tr("خالصين", "PAID"), Modifier.fillMaxWidth()) }
    }
}

/** Canvas "الختم والإضافات" extras: signature, InstaPay QR, stickers. Selected = forest/lime, Pro mark when free. */
@Composable
private fun ExtrasRow(uiState: ReceiptStudioUiState, onIntent: (ReceiptStudioIntent) -> Unit) {
    val st = uiState.style
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(tr("الإضافات", "Extras"), style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ExtraChip(tr("توقيعك", "Signature"), st.signature.isNotEmpty, !uiState.isPro) { onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Signature)) }
            ExtraChip(tr("QR إنستاباي", "InstaPay QR"), st.instapayQr, !uiState.isPro) { onIntent(ReceiptStudioIntent.InstapayToggled) }
            ExtraChip(tr("ستيكرز", "Stickers") + if (st.stickers.isNotEmpty()) " ${st.stickers.size}" else "", st.stickers.isNotEmpty(), !uiState.isPro) { onIntent(ReceiptStudioIntent.PageOpened(StudioPage.Stickers)) }
        }
    }
}

@Composable
private fun ExtraChip(text: String, on: Boolean, locked: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(999.dp)).background(if (on) AppColors.Hero else AppColors.Card)
            .border(1.5.dp, if (on) AppColors.Hero else AppColors.Border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        if (on) AppIconView(AppIcon.Check, size = 12.dp, tint = AppColors.Action)
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = if (on) AppColors.Action else AppColors.Text, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium))
        if (locked) AppIconView(AppIcon.Sparkle, size = 12.dp, tint = if (on) AppColors.Action else AppColors.Text2)
    }
}

/**
 * "توقيعك" pad: a paper-coloured card you sign with your finger (strokes in the theme ink, normalised 0..1),
 * dashed baseline, "امسح" to clear and lime "استخدم التوقيع" to apply. Saving an empty pad removes the signature.
 */
@Composable
private fun SignaturePad(initial: Signature, theme: ReceiptTheme, onSave: (List<List<Pair<Float, Float>>>) -> Unit) {
    val strokes = remember { mutableStateListOf<List<Pair<Float, Float>>>().apply { addAll(initial.strokes) } }
    var current by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    val ink = Color(theme.ink)
    Text(tr("وقّع بصباعك جوه المربع.", "Sign with your finger inside the box."), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp))
    Box(
        Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(24.dp)).background(Color(theme.paper))
            .border(1.5.dp, AppColors.Border, RoundedCornerShape(24.dp)),
    ) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { o -> current = listOf(o.x / size.width to o.y / size.height) },
                    onDrag = { change, _ ->
                        change.consume()
                        current = current + ((change.position.x / size.width).coerceIn(0f, 1f) to (change.position.y / size.height).coerceIn(0f, 1f))
                    },
                    onDragEnd = { if (current.size > 1) strokes.add(current); current = emptyList() },
                    onDragCancel = { current = emptyList() },
                )
            },
        ) {
            val base = size.height * 0.78f
            drawLine(ink.copy(alpha = 0.25f), Offset(24.dp.toPx(), base), Offset(size.width - 24.dp.toPx(), base), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
            (strokes + listOf(current)).forEach { st ->
                if (st.size < 2) return@forEach
                val path = Path()
                st.forEachIndexed { i, (x, y) -> if (i == 0) path.moveTo(x * size.width, y * size.height) else path.lineTo(x * size.width, y * size.height) }
                drawPath(path, ink, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        if (strokes.isEmpty() && current.isEmpty()) Text(
            tr("وقّع هنا", "Sign here"), modifier = Modifier.align(Alignment.Center),
            style = MaterialTheme.typography.titleMedium.copy(color = ink.copy(alpha = 0.25f)),
        )
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("امسح", "Clear"), { strokes.clear(); current = emptyList() }, Modifier.weight(1f).height(54.dp), style = PillStyle.Ghost)
        PillButton(if (strokes.isEmpty()) tr("من غير توقيع", "No signature") else tr("استخدم التوقيع", "Use signature"), { onSave(strokes.toList()) }, Modifier.weight(1f).height(54.dp))
    }
}

/** "ستيكرز": 6-column emoji grid; up to 4 picked (lime ring + order number). Preview above updates live. */
@Composable
private fun StickersPage(uiState: ReceiptStudioUiState, onIntent: (ReceiptStudioIntent) -> Unit) {
    val picked = uiState.style.stickers
    Text(
        tr("اختار لحد ${ReceiptStyle.MAX_STICKERS} ستيكرز (${picked.size}/${ReceiptStyle.MAX_STICKERS}).", "Pick up to ${ReceiptStyle.MAX_STICKERS} stickers (${picked.size}/${ReceiptStyle.MAX_STICKERS})."),
        style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2, fontSize = 13.sp),
    )
    ReceiptStyle.STICKERS.chunked(6).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { e ->
                val idx = picked.indexOf(e)
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(16.dp)).background(if (idx >= 0) AppColors.Mint else AppColors.Card)
                        .border(if (idx >= 0) 2.dp else 1.dp, if (idx >= 0) AppColors.Hero else AppColors.Border, RoundedCornerShape(16.dp))
                        .clickable { onIntent(ReceiptStudioIntent.StickerToggled(e)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(e, fontSize = 24.sp)
                    if (idx >= 0) Box(
                        Modifier.align(Alignment.TopStart).padding(4.dp).size(16.dp).clip(CircleShape).background(AppColors.Action),
                        contentAlignment = Alignment.Center,
                    ) { Text("${idx + 1}", style = MaterialTheme.typography.labelSmall.copy(color = AppColors.OnAction, fontSize = 10.sp, fontWeight = FontWeight.Bold)) }
                }
            }
            repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
