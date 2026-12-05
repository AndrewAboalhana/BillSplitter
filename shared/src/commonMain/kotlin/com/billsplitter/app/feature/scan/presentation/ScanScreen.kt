package com.billsplitter.app.feature.scan.presentation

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
    val failed = uiState.phase == ScanPhase.Upload && uiState.errorMessage != null
    val (title, subtitle) = when {
        failed -> "مقدرناش نقرأ الفاتورة" to "جرّب صورة أوضح أو أدخل الأصناف يدوي."
        uiState.phase == ScanPhase.Scanning -> "بنقرأ الفاتورة…" to "ثواني وهنجهّز كل حاجة"
        uiState.phase == ScanPhase.Items -> "راجع الأصناف" to "اتأكد إن الأسعار مظبوطة قبل ما نكمّل."
        else -> "فاتورة جديدة" to "صوّر الفاتورة أو ارفعها من المعرض."
    }
    StepScaffold(
        snackbar = snackbar,
        title = title,
        subtitle = subtitle,
        onBack = if (uiState.phase == ScanPhase.Scanning) null else { { onIntent(ScanIntent.BackClicked) } },
        secondaryLabel = if (failed) "أدخل يدوي" else "رجوع",
        bottomLabel = when { failed -> "جرّب تاني"; uiState.phase == ScanPhase.Items -> "التالي"; else -> null },
        onBottomClick = { if (failed) onIntent(ScanIntent.RetryClicked) else onIntent(ScanIntent.NextClicked) },
    ) {
        when (uiState.phase) {
            ScanPhase.Upload -> UploadSection(uiState.errorMessage, onIntent)
            ScanPhase.Scanning -> ScanningSection()
            ScanPhase.Items -> ItemsSection(uiState, onIntent)
        }
    }

    if (uiState.showConsentDialog) ConsentDialog(onAccept = { onIntent(ScanIntent.ConsentAccepted) }, onDismiss = { onIntent(ScanIntent.ConsentDismissed) })
}

@Composable
private fun UploadSection(error: String?, onIntent: (ScanIntent) -> Unit) {
    if (error != null) {
        // Figma "AR/13 Error scan failed". The failed state's secondary pill is "enter manually" (wired below).
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { StateIllustration(AppIcon.Alert, AppColors.Blush, AppColors.Red) }
        Banner(BannerKind.Error, error)
        Text("نصايح لصورة أحسن", style = MaterialTheme.typography.titleMedium)
        FeatureRow(AppIcon.Camera, "إضاءة كويسة", "صوّر الفاتورة في مكان منوّر")
        FeatureRow(AppIcon.Receipt, "الفاتورة كاملة", "خلّي الفاتورة مفرودة وتظهر بالكامل")
        GhostButton("أدخل يدوي", { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.fillMaxWidth())
        return
    }
    UploadZone(onGallery = { onIntent(ScanIntent.GalleryClicked) }, onCamera = { onIntent(ScanIntent.CameraClicked) })
    SoftButton("أدخل الأصناف يدوي", { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.fillMaxWidth())
    Banner(BannerKind.Info, "بعد القراءة تقدر تضيف الأصناف وتعدّلها.")
}

@Composable
private fun ScanningSection() {
    // Figma "AR/06 Scanning": illustration + three progress rows. Row copy is ours (the file only names the rows).
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { PulsingIllustration(AppIcon.Receipt, AppColors.Mint, AppColors.Gold) }
    FeatureRow(AppIcon.Camera, "بنقرأ الصورة", "بنحدد الأصناف والأسعار", Modifier.breathing(0))
    FeatureRow(AppIcon.Calc, "بنحسب", "المجموع والخدمة والضريبة", Modifier.breathing(300))
    FeatureRow(AppIcon.Users, "بنجهّز التقسيم", "تقدر توزّع على صحابك بعد لحظات", Modifier.breathing(600))
}

@Composable
private fun ItemsSection(uiState: ScanUiState, onIntent: (ScanIntent) -> Unit) {
    val cur = currencyLabel(uiState.currency)
    if (uiState.items.isEmpty()) {
        Banner(BannerKind.Info, "مفيش أصناف لسه. ضيف من تحت.")
    }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        uiState.items.forEach { item ->
            ItemRowCard(
                name = item.name, caption = "", price = item.price.format2(), selectable = false,
                trailingContent = { DelButton { onIntent(ScanIntent.ItemRemoved(item.id)) } },
            )
        }
    }
    AddItemRow(onIntent)

    Text("الرسوم الإضافية", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RateBox("خدمة %", uiState.serviceRateText, { onIntent(ScanIntent.ServiceRateChanged(it)) }, Modifier.weight(1f))
        RateBox("ضريبة %", uiState.vatRateText, { onIntent(ScanIntent.VatRateChanged(it)) }, Modifier.weight(1f))
    }
    Totals(uiState, cur)
}

@Composable
private fun AddItemRow(onIntent: (ScanIntent) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        AppField(name, { name = it }, "اسم الصنف...", Modifier.weight(1f))
        AppField(price, { price = it }, "السعر", Modifier.width(90.dp), KeyboardType.Decimal, textAlign = TextAlign.Center)
        AddButton {
            onIntent(ScanIntent.AddItem(name, price))
            if (name.isNotBlank() && price.isNotBlank()) { name = ""; price = "" }
        }
    }
}

/** Figma "RateBox" (web .rate-box). */
@Composable
private fun RateBox(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.Border), shape).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold, textAlign = TextAlign.Center, fontSize = 16.sp),
            cursorBrush = SolidColor(AppColors.Gold),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            decorationBox = { inner ->
                if (value.isEmpty()) Text("0", style = MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold.copy(alpha = 0.4f), fontSize = 16.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                inner()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Figma BreakdownCard under the items. */
@Composable
private fun Totals(uiState: ScanUiState, cur: String) {
    val net = uiState.items.sumOf { it.price }
    val svcRate = uiState.serviceRateText.toDoubleOrZero()
    val vatRate = uiState.vatRateText.toDoubleOrZero()
    val svc = net * svcRate / 100
    val vat = (net + svc) * vatRate / 100
    val rows = buildList {
        add("المجموع الفرعي" to net.format2())
        if (svcRate > 0) add("الخدمة ${svcRate.toInputText()}%" to svc.format2())
        if (vatRate > 0) add("الضريبة ${vatRate.toInputText()}%" to vat.format2())
    }
    BreakdownCard(rows, "الإجمالي", "${(net + svc + vat).format2()} $cur")
}

private val previewItems = listOf(BillItem("i0", "برجر كلاسيك", 185.0), BillItem("i1", "بيتزا مارجريتا", 160.0), BillItem("i2", "عصير برتقال", 45.0))

@Preview
@Composable
private fun ScanUploadPreview() { AppTheme { ScanContent(ScanUiState(), remember { SnackbarHostState() }) {} } }

@Preview
@Composable
private fun ScanScanningPreview() { AppTheme { ScanContent(ScanUiState(isLoading = true), remember { SnackbarHostState() }) {} } }

@Preview
@Composable
private fun ScanErrorPreview() {
    AppTheme { ScanContent(ScanUiState(errorMessage = "خلّصت الـ 5 مسحات بتوع النهارده — بيتجدد 12 بالليل. تقدر تدخل الأصناف يدوي"), remember { SnackbarHostState() }) {} }
}

@Preview
@Composable
private fun ScanItemsPreview() {
    AppTheme { ScanContent(ScanUiState(items = previewItems, serviceRateText = "12", vatRateText = "14", currency = "ج.م"), remember { SnackbarHostState() }) {} }
}

@Preview
@Composable
private fun ScanConsentPreview() { AppTheme { ScanContent(ScanUiState(showConsentDialog = true), remember { SnackbarHostState() }) {} } }
