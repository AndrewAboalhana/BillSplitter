/**
 * ScanScreen
 *
 * Created by Andrew Abo Alhana — AA
 */
﻿package com.billsplitter.app.feature.scan.presentation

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
        onBack = { onIntent(ScanIntent.BackClicked) },
        bottomLabel = if (uiState.phase == ScanPhase.Items) tr("التالي", "Next") else null,
        onBottomClick = { onIntent(ScanIntent.NextClicked) },
    ) {
        when {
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
    Viewfinder(height = 380.dp)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(tr("الكاميرا", "Camera"), { onIntent(ScanIntent.CameraClicked) }, Modifier.weight(1f), icon = AppIcon.Camera)
        PillButton(tr("المعرض", "Gallery"), { onIntent(ScanIntent.GalleryClicked) }, Modifier.weight(1f), style = PillStyle.Ghost, icon = AppIcon.Receipt)
    }
    TextLink(tr("أدخل الأصناف يدوي", "Enter items manually"), { onIntent(ScanIntent.EnterManuallyClicked) })
}

/** Canvas "Scan failed + daily limit". */
@Composable
private fun FailedSection(error: String, onIntent: (ScanIntent) -> Unit) {
    SplitCard(padding = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(AppIcon.Receipt, AppColors.Peach, AppColors.OnPeach, size = 64.dp, iconSize = 30.dp)
            Text(tr("مقدرناش نقرأ الفاتورة", "We couldn't read the receipt"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(error, style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(tr("جرّب تاني", "Try again"), { onIntent(ScanIntent.RetryClicked) }, Modifier.weight(1f))
                PillButton(tr("أدخل يدوي", "Enter manually"), { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.weight(1f), style = PillStyle.Ghost)
            }
        }
    }
    SplitCard(gap = 10.dp) {
        Text(tr("نصايح لصورة أحسن", "Tips for a better photo"), style = MaterialTheme.typography.titleMedium)
        TipLine(tr("إضاءة كويسة", "Good lighting"), tr("صوّر في مكان منوّر", "Somewhere well lit"))
        TipLine(tr("الفاتورة كاملة", "The whole receipt"), tr("مفرودة وباينة كلها", "Flat and fully visible"))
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
            androidx.compose.foundation.layout.Box(Modifier.align(Alignment.CenterHorizontally).size(200.dp), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().clip(CircleShape).background(AppColors.Accent.copy(alpha = 0.35f)).breathing(0))
                androidx.compose.foundation.layout.Box(Modifier.size(140.dp).clip(CircleShape).background(AppColors.Accent.copy(alpha = 0.6f)))
                AppLogo(80.dp, background = AppColors.Action, left = AppColors.OnAction, right = AppColors.Accent)
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("بنقرأ الفاتورة…", "Reading the receipt…"), style = MaterialTheme.typography.headlineMedium.copy(color = AppColors.OnHero))
                Text(tr("ثواني وهنجهّز كل حاجة", "A few seconds and we'll have everything ready"), style = MaterialTheme.typography.bodyMedium.copy(color = AppColors.OnHero.copy(alpha = 0.75f)))
            }
            var step by remember { mutableIntStateOf(0) }
            LaunchedEffect(Unit) { while (step < 2) { delay(1800); step++ } }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.06f)).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                listOf(
                    tr("بنقرأ الصورة", "Reading the photo"),
                    tr("بنطلّع الأصناف والأسعار", "Finding items and prices"),
                    tr("الخدمة والضريبة والتوصيل", "Service, VAT and delivery"),
                ).forEachIndexed { i, t ->
                    val st = when { i < step -> 2; i == step -> 1; else -> 0 }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.alpha(if (st == 0) 0.55f else 1f)) {
                        StepDot(st)
                        Text(t, style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.OnHero))
                    }
                }
            }
        }
    }
}

/** Canvas "Review items + adjustments": found-strip, items in one card with an add row, adjustments, total. */
@Composable
private fun ItemsSection(uiState: ScanUiState, onIntent: (ScanIntent) -> Unit) {
    val cur = currencyLabel(uiState.currency)
    if (uiState.items.isEmpty()) {
        InfoStrip(tr("مفيش أصناف لسه. ضيف من تحت.", "No items yet. Add some below."), StripKind.Info)
    } else {
        InfoStrip(tr("عندك ${uiState.items.size} أصناف — اتأكد إن الأسعار مظبوطة", "${uiState.items.size} items — make sure the prices are right"), StripKind.Success, icon = AppIcon.Check)
    }
    SplitCard(padding = 16.dp, gap = 0.dp) {
        uiState.items.forEachIndexed { i, item ->
            if (i > 0) RowDivider()
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(item.price.format2(), style = MaterialTheme.typography.titleMedium)
                DelButton { onIntent(ScanIntent.ItemRemoved(item.id)) }
            }
        }
        if (uiState.items.isNotEmpty()) RowDivider()
        AddItemRow(onIntent)
    }
    AdjustmentsSection(uiState, cur, onIntent)
    Totals(uiState, cur)
}

@Composable
private fun AddItemRow(onIntent: (ScanIntent) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        AppField(name, { name = it }, tr("صنف جديد...", "New item..."), Modifier.weight(1f))
        AppField(price, { price = it }, tr("السعر", "Price"), Modifier.width(90.dp), KeyboardType.Decimal, textAlign = TextAlign.Center)
        AddButton {
            onIntent(ScanIntent.AddItem(name, price))
            if (name.isNotBlank() && price.isNotBlank()) { name = ""; price = "" }
        }
    }
}

/** Figma BreakdownCard under the items. */
@Composable
private fun Totals(uiState: ScanUiState, cur: String) {
    val t = uiState.totals
    val bill = uiState.bill
    val rows = buildList {
        add(tr("المجموع الفرعي", "Subtotal") to t.net.format2())
        if (t.discount > 0) add(tr("الخصم", "Discount") to "-${t.discount.format2()}")
        if (t.service > 0) add(tr("الخدمة ${bill.effectiveServiceRate.toInputText()}%", "Service ${bill.effectiveServiceRate.toInputText()}%") to t.service.format2())
        if (t.vat > 0) add(tr("الضريبة ${bill.effectiveVatRate.toInputText()}%", "VAT ${bill.effectiveVatRate.toInputText()}%") to t.vat.format2())
        if (t.delivery > 0) add(tr("التوصيل", "Delivery") to t.delivery.format2())
        if (t.tip > 0) add(tr("البقشيش", "Tip") to t.tip.format2())
        if (t.deposit > 0) add(tr("العربون", "Deposit") to "-${t.deposit.format2()}")
    }
    BreakdownCard(rows, tr("الإجمالي", "Total"), "${t.total.format2()} $cur")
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
