/**
 * ScanScreen — "New bill" step 1 (canvas "Split — New Identity" › Scan / Scanning / Scan failed + Review).
 *
 * One screen, four phases driven by [ScanUiState.phase]:
 * 1. Upload ("فاتورة جديدة"): top bar with the back circle (no bottom bar). A tall forest viewfinder (tilted mock
 *    receipt + lime frame), then two pills: lime "الكاميرا" and ghost "المعرض", and the "أدخّل الأصناف يدوي" link.
 *    First scan → AI-consent bottom sheet ([ConsentDialog]): mint check tile, title, privacy copy, "موافق" / "مش دلوقتي".
 * 2. Scanning: full forest screen — ScanOrbit (rotating lime arc, scan line over the logo, breathing discs),
 *    "بنقرا الفاتورة…", an easing lime progress bar, three steps with spinning/check dots.
 * 3. Failed:
 *    - read error → white card (peach receipt tile, "مقدرناش نقرا الفاتورة", the reason, "جرّب تاني" / "أدخّل يدوي")
 *      + "نصايح لصورة أحسن" tips card;
 *    - daily limit ([ScanUiState.limitReached]) → forest card "خلّصت مسحات النهارده" with the "n / n" peach chip,
 *      reset note (midnight Cairo) and a lime "أدخّل يدوي" pill. Lime "اعرف عن Pro" link → Pro.
 * 4. Review ("راجع الأصناف"): mint strip "استخرجنا N أصناف + اكتشفنا الخدمة والضريبة"; white items card (name, price,
 *    muted trash) ending with a "+ صنف جديد" link that reveals name/price fields; "ظبط الفاتورة" card
 *    ([AdjustmentsSection]); a "الإجمالي" line; lime "التالي" at the bottom.
 *
 * State: [ScanUiState]; actions: [ScanIntent]; navigation/pickers: [ScanUiEffect].
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.scan.presentation

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import com.billsplitter.app.core.ui.ChipKind
import com.billsplitter.app.core.ui.StatusChip
import com.billsplitter.app.core.i18n.tr
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.alpha
import com.billsplitter.app.core.ui.AppLogo
import com.billsplitter.app.core.ui.IconTile
import com.billsplitter.app.core.ui.InfoStrip
import com.billsplitter.app.core.ui.PillButton
import com.billsplitter.app.core.ui.PillStyle
import com.billsplitter.app.core.ui.RowDivider
import com.billsplitter.app.core.ui.SplitCard
import com.billsplitter.app.core.ui.StepDot
import com.billsplitter.app.core.ui.StripKind
import com.billsplitter.app.core.ui.TextLink
import com.billsplitter.app.core.ui.Viewfinder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.billsplitter.app.core.base.CollectEffects
import com.billsplitter.app.core.ui.AddButton
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppField
import com.billsplitter.app.core.ui.AppTheme
import com.billsplitter.app.core.ui.ConsentDialog
import com.billsplitter.app.core.ui.DelButton
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.ListCard
import com.billsplitter.app.core.ui.SecTitle
import com.billsplitter.app.core.ui.StepScaffold
import com.billsplitter.app.core.ui.UploadZone
import com.billsplitter.app.core.ui.currencyLabel
import com.billsplitter.app.core.ui.format2
import com.billsplitter.app.core.ui.toDoubleOrZero
import com.billsplitter.app.core.ui.toInputText
import com.billsplitter.app.feature.bill.domain.model.BillItem
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.Banner
import com.billsplitter.app.core.ui.BannerKind
import com.billsplitter.app.core.ui.BreakdownCard
import com.billsplitter.app.core.ui.FeatureRow
import com.billsplitter.app.core.ui.ItemRowCard
import com.billsplitter.app.core.ui.SoftButton
import com.billsplitter.app.core.ui.PulsingIllustration
import com.billsplitter.app.core.ui.StateIllustration
import com.billsplitter.app.core.ui.breathing
import androidx.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ScanScreen(
    onNavigateBack: () -> Unit,
    onNavigateToPeople: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onNavigateToPro: () -> Unit,
    viewModel: ScanViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val onPicked: (PlatformFile?) -> Unit = { file ->
        if (file != null) scope.launch { viewModel.onIntent(ScanIntent.ImagePicked(file.readBytes())) }
    }
    val galleryLauncher = rememberFilePickerLauncher(type = FileKitType.Image) { onPicked(it) }
    val cameraLauncher = rememberCameraPickerLauncher { onPicked(it) }

    CollectEffects(viewModel.effect) { effect ->
        when (effect) {
            ScanUiEffect.Navigation.NavigateBack -> onNavigateBack()
            ScanUiEffect.Navigation.ToPeople -> onNavigateToPeople()
            ScanUiEffect.Navigation.ToSettings -> onNavigateToSettings()
            ScanUiEffect.Navigation.ToAuth -> onNavigateToAuth()
            ScanUiEffect.Navigation.ToPro -> onNavigateToPro()
            is ScanUiEffect.Ui.ShowMessage -> scope.launch { snackbar.showSnackbar(effect.message) }
            ScanUiEffect.Ui.LaunchCamera -> cameraLauncher.launch()
            ScanUiEffect.Ui.LaunchGallery -> galleryLauncher.launch()
        }
    }

    ScanContent(uiState, snackbar, viewModel::onIntent)
}

@Composable
private fun ScanContent(uiState: ScanUiState, snackbar: SnackbarHostState, onIntent: (ScanIntent) -> Unit) {
    if (uiState.phase == ScanPhase.Scanning) {
        ScanningScreen()
        return
    }
    val failed = uiState.phase == ScanPhase.Upload && uiState.errorMessage != null
    val title = when {
        uiState.phase == ScanPhase.Items -> tr("راجع الأصناف", "Review the items")
        else -> tr("فاتورة جديدة", "New bill")
    }
    StepScaffold(
        snackbar = snackbar,
        title = title,
        // Upload/failed use the top back circle only (canvas); review keeps the bottom "رجوع" + "التالي" bar.
        topBack = { onIntent(ScanIntent.BackClicked) },
        bottomLabel = if (uiState.phase == ScanPhase.Items) tr("التالي", "Next") else null,
        onBottomClick = { onIntent(ScanIntent.NextClicked) },
    ) {
        when {
            failed && uiState.limitReached -> LimitSection(uiState.quotaLimit, onIntent)
            failed -> FailedSection(uiState.errorMessage.orEmpty(), onIntent)
            uiState.phase == ScanPhase.Upload -> UploadSection(onIntent)
            else -> ItemsSection(uiState, onIntent)
        }
    }

    if (uiState.showConsentDialog) ConsentDialog(onAccept = { onIntent(ScanIntent.ConsentAccepted) }, onDismiss = { onIntent(ScanIntent.ConsentDismissed) })
}

/** Canvas "New bill": viewfinder, camera (lime) + gallery (ghost), manual link. */
@Composable
private fun UploadSection(onIntent: (ScanIntent) -> Unit) {
    Viewfinder(height = 540.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("الكاميرا", "Camera"), { onIntent(ScanIntent.CameraClicked) }, Modifier.weight(1f), icon = AppIcon.Camera)
        PillButton(tr("المعرض", "Gallery"), { onIntent(ScanIntent.GalleryClicked) }, Modifier.weight(1f), style = PillStyle.Ghost, icon = AppIcon.Image)
    }
    TextLink(tr("أدخّل الأصناف يدوي", "Enter items manually"), { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.fillMaxWidth())
}

/** Canvas "Scan failed + daily limit". */
@Composable
private fun FailedSection(error: String, onIntent: (ScanIntent) -> Unit) {
    SplitCard(padding = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(AppIcon.Receipt, AppColors.Peach, AppColors.OnPeach, size = 64.dp, iconSize = 30.dp)
            Text(tr("مقدرناش نقرا الفاتورة", "We couldn't read the receipt"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(error, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(tr("جرّب تاني", "Try again"), { onIntent(ScanIntent.RetryClicked) }, Modifier.weight(1f))
                PillButton(tr("أدخّل يدوي", "Enter manually"), { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.weight(1f), style = PillStyle.Ghost)
            }
        }
    }
    SplitCard(gap = 10.dp) {
        Text(tr("نصايح لصورة أحسن", "Tips for a better photo"), style = MaterialTheme.typography.titleMedium)
        TipLine(tr("إضاءة كويسة", "Good lighting"), tr("صوّر في مكان منوّر", "Somewhere well lit"))
        TipLine(tr("الفاتورة كاملة", "The whole receipt"), tr("مفرودة وباينة كلها", "Flat and fully visible"))
    }
}

/** Canvas "Scan failed + daily limit" forest card, with the lime "اعرف عن Pro" link (Pro = 30 scans a day). */
@Composable
private fun LimitSection(limit: Int, onIntent: (ScanIntent) -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(AppColors.Hero).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("خلّصت مسحات النهارده", "Today's scans are used up"), style = MaterialTheme.typography.titleMedium.copy(color = AppColors.OnHero), modifier = Modifier.weight(1f))
            StatusChip("$limit / $limit", ChipKind.Owe)
        }
        Text(
            tr("بتتجدد ١٢ بالليل بتوقيت القاهرة. تقدر تدخّل الأصناف يدوي.", "They reset at midnight Cairo time. You can enter the items manually."),
            style = MaterialTheme.typography.bodySmall.copy(color = AppColors.OnHero.copy(alpha = 0.8f), lineHeight = 21.sp),
        )
        PillButton(tr("أدخّل يدوي", "Enter manually"), { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.fillMaxWidth())
        com.billsplitter.app.core.ui.TextLink(tr("عايز مسحات أكتر؟ اعرف عن Pro", "Want more scans? Learn about Pro"), { onIntent(ScanIntent.ProClicked) }, color = AppColors.Action)
    }
}

@Composable
private fun TipLine(title: String, body: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        com.billsplitter.app.core.ui.AppIconView(AppIcon.Check, size = 16.dp, tint = AppColors.Green)
        Text("$title — $body", style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text))
    }
}

/** Canvas "Reading the receipt": full forest screen, discs + logo, three steps. */
@Composable
private fun ScanningScreen() {
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize().background(AppColors.Hero).windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.fillMaxWidth().widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
            // Rotating lime arc + scan line sweeping over the logo + breathing discs.
            com.billsplitter.app.core.ui.ScanOrbit(Modifier.align(Alignment.CenterHorizontally))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("بنقرا الفاتورة…", "Reading the receipt…"), style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero))
                Text(tr("ثواني وكل حاجة تبقى جاهزة", "A few seconds and everything is ready"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero.copy(alpha = 0.75f)))
            }
            var step by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) { while (step < 2) { delay(1800); step++ } }
            // Smooth overall progress: eases toward the current step and keeps creeping while the last one runs.
            val progress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = when (step) { 0 -> 0.3f; 1 -> 0.62f; else -> 0.9f },
                animationSpec = androidx.compose.animation.core.tween(1600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                label = "scanProgress",
            )
            androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.12f))) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(progress).height(6.dp).clip(RoundedCornerShape(3.dp)).background(AppColors.Action))
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                listOf(
                    if (step > 0) tr("قرينا الصورة", "Photo read") else tr("بنقرا الصورة", "Reading the photo"),
                    tr("بنطلّع الأصناف والأسعار", "Finding items and prices"),
                    tr("الخدمة والضريبة والتوصيل", "Service, VAT and delivery"),
                ).forEachIndexed { i, t ->
                    val st = when { i < step -> 2; i == step -> 1; else -> 0 }
                    val a by androidx.compose.animation.core.animateFloatAsState(if (st == 0) 0.55f else 1f, androidx.compose.animation.core.tween(400), label = "stepAlpha")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(a)) {
                        StepDot(st)
                        androidx.compose.animation.AnimatedContent(t, label = "stepText") { txt -> Text(txt, style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.OnHero)) }
                    }
                }
            }
        }
    }
}

/** Canvas "Review items + adjustments": found-strip, items in one card (tap a row to edit its name/price, trash to remove) with an add row, adjustments, total. */
@Composable
private fun ItemsSection(uiState: ScanUiState, onIntent: (ScanIntent) -> Unit) {
    val cur = currencyLabel(uiState.currency)
    if (uiState.items.isEmpty()) {
        InfoStrip(tr("مفيش أصناف لسه. ضيف من تحت.", "No items yet. Add some below."), StripKind.Info)
    } else {
        val found = buildList {
            if (uiState.bill.serviceRate > 0.0) add(tr("الخدمة", "service"))
            if (uiState.bill.vatRate > 0.0) add(tr("الضريبة", "VAT"))
        }
        val extra = if (found.isEmpty()) "" else tr(" + اكتشفنا ", " + found ") + found.joinToString(tr(" و", " and "))
        InfoStrip(tr("استخرجنا ${uiState.items.size} أصناف", "Found ${uiState.items.size} items") + extra, StripKind.Success, icon = AppIcon.Check)
    }
    var editingId by remember { mutableStateOf<String?>(null) }
    SplitCard(padding = 16.dp, gap = 0.dp) {
        uiState.items.forEachIndexed { i, item ->
            if (i > 0) RowDivider()
            if (editingId == item.id) {
                EditItemRow(item.name, item.price.format2(), item.qty, onCancel = { editingId = null }) { n, p, q ->
                    onIntent(ScanIntent.ItemEdited(item.id, n, p, q))
                    if (n.isNotBlank() && p.isNotBlank()) editingId = null
                }
            } else Row(
                // Tap the row to fix a name/price the AI read wrong.
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { editingId = item.id }.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                if (item.qty > 1) QtyBadge(item.qty)
                Column(Modifier.weight(1f)) {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                    if (item.qty > 1) Text(tr("${item.unitPrice.format2()} للواحدة", "${item.unitPrice.format2()} each"), style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2))
                }
                Text(item.price.format2(), style = MaterialTheme.typography.titleMedium)
                com.billsplitter.app.core.ui.AppIconView(AppIcon.Sliders, size = 17.dp, tint = AppColors.Text3)
                com.billsplitter.app.core.ui.AppIconView(AppIcon.Trash, size = 18.dp, tint = AppColors.Text3, modifier = Modifier.clip(CircleShape).clickable { onIntent(ScanIntent.ItemRemoved(item.id)) })
            }
        }
        AddItemRow(onIntent)
    }
    AdjustmentsSection(uiState, cur, onIntent)
    Totals(uiState, cur)
}

/** Lime "5×" pill for multi-unit lines. */
@Composable
private fun QtyBadge(qty: Int) {
    Text(
        "$qty×",
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(AppColors.Action).padding(horizontal = 7.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelLarge.copy(color = AppColors.OnAction, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
    )
}

/**
 * Inline editor for one item: name, −/+ quantity (if the AI misread it) and the line-total price;
 * lime check to save, ✕ to cancel.
 */
@Composable
private fun EditItemRow(initialName: String, initialPrice: String, initialQty: Int, onCancel: () -> Unit, onSave: (String, String, Int) -> Unit) {
    var name by remember { mutableStateOf(initialName) }
    var price by remember { mutableStateOf(initialPrice) }
    var qty by remember { mutableStateOf(initialQty) }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("العدد", "Qty"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2))
            StepButton("−", qty > 1) { qty-- }
            Text("$qty", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
            StepButton("+", qty < 99) { qty++ }
            if (qty > 1) Text(
                tr("السعر = إجمالي الـ $qty", "Price = total of $qty"),
                style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Text2),
            )
        }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        AppField(name, { name = it }, tr("اسم الصنف", "Item name"), Modifier.weight(1f))
        AppField(price, { price = it }, tr("السعر", "Price"), Modifier.width(86.dp), KeyboardType.Decimal, textAlign = TextAlign.Center)
        androidx.compose.foundation.layout.Box(
            Modifier.size(40.dp).clip(CircleShape).background(AppColors.Action).clickable { onSave(name, price, qty) },
            contentAlignment = Alignment.Center,
        ) { com.billsplitter.app.core.ui.AppIconView(AppIcon.Check, size = 18.dp, tint = AppColors.OnAction) }
        com.billsplitter.app.core.ui.AppIconView(AppIcon.Close, size = 18.dp, tint = AppColors.Text3, modifier = Modifier.clip(CircleShape).clickable(onClick = onCancel))
    }
    }
}

@Composable
private fun AddItemRow(onIntent: (ScanIntent) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(false) }
    // Canvas: a "+ صنف جديد" link row; tapping it reveals the name/price fields.
    if (!open) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { open = true }.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            com.billsplitter.app.core.ui.AppIconView(AppIcon.Plus, size = 18.dp, tint = AppColors.Gold)
            Text(tr("صنف جديد", "New item"), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold, fontSize = 14.sp))
        }
        return
    }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        AppField(name, { name = it }, tr("صنف جديد...", "New item..."), Modifier.weight(1f))
        AppField(price, { price = it }, tr("السعر", "Price"), Modifier.width(90.dp), KeyboardType.Decimal, textAlign = TextAlign.Center)
        AddButton {
            onIntent(ScanIntent.AddItem(name, price))
            if (name.isNotBlank() && price.isNotBlank()) { name = ""; price = "" }
        }
    }
}

/** Canvas: a single "الإجمالي" line above the "التالي" button (the full breakdown lives on Summary). */
@Composable
private fun Totals(uiState: ScanUiState, cur: String) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(tr("الإجمالي", "Total"), style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.Text2), modifier = Modifier.weight(1f))
        Text("${uiState.totals.total.format2()} $cur", style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold))
    }
}

private val previewItems = listOf(BillItem("i0", tr("برجر كلاسيك", "Classic burger"), 185.0), BillItem("i1", tr("بيتزا مارجريتا", "Margherita pizza"), 160.0), BillItem("i2", tr("عصير برتقال", "Orange juice"), 45.0))

@Preview
@Composable
private fun ScanUploadPreview() { AppTheme { ScanContent(ScanUiState(), remember { SnackbarHostState() }) {} } }

@Preview
@Composable
private fun ScanScanningPreview() { AppTheme { ScanContent(ScanUiState(isLoading = true), remember { SnackbarHostState() }) {} } }

@Preview
@Composable
private fun ScanErrorPreview() {
    AppTheme { ScanContent(ScanUiState(errorMessage = tr("خلّصت الـ 3 مسحات بتوع النهارده — بيتجدد 12 بالليل. تقدر تدخل الأصناف يدوي", "You've used today's 3 scans — they reset at midnight. You can enter items manually")), remember { SnackbarHostState() }) {} }
}

@Preview
@Composable
private fun ScanItemsPreview() {
    AppTheme { ScanContent(ScanUiState(items = previewItems, bill = com.billsplitter.app.feature.bill.domain.model.Bill(serviceRate = 12.0, vatRate = 14.0), currency = tr("ج.م", "EGP")), remember { SnackbarHostState() }) {} }
}

@Preview
@Composable
private fun ScanConsentPreview() { AppTheme { ScanContent(ScanUiState(showConsentDialog = true), remember { SnackbarHostState() }) {} } }

/** 32dp round −/+ button. */
@Composable
private fun StepButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Box(
        Modifier.size(32.dp).clip(CircleShape).background(if (enabled) AppColors.Bg3 else AppColors.Bg3.copy(alpha = 0.4f)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = MaterialTheme.typography.titleMedium.copy(color = if (enabled) AppColors.Text else AppColors.Text3)) }
}
