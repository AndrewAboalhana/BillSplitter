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
import com.billsplitter.app.core.ui.ErrorCard
import com.billsplitter.app.core.ui.GhostButton
import com.billsplitter.app.core.ui.GoldPanel
import com.billsplitter.app.core.ui.Hint
import com.billsplitter.app.core.ui.ListCard
import com.billsplitter.app.core.ui.ScanLoader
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
    StepScaffold(
        snackbar = snackbar,
        step = 0,
        onSettings = { onIntent(ScanIntent.SettingsClicked) },
        onBack = { onIntent(ScanIntent.BackClicked) },
        bottomLabel = "التالي →",
        bottomEnabled = uiState.phase == ScanPhase.Items,
        onBottomClick = { onIntent(ScanIntent.NextClicked) },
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
        ErrorCard(
            title = "ماقدرناش نمسح الفاتورة",
            detail = error,
            primary = "↩ جرب تاني" to { onIntent(ScanIntent.RetryClicked) },
            secondary = "✏️ أدخل يدوياً" to { onIntent(ScanIntent.EnterManuallyClicked) },
        )
        return
    }
    UploadZone(onGallery = { onIntent(ScanIntent.GalleryClicked) }, onCamera = { onIntent(ScanIntent.CameraClicked) })
    GhostButton("✏️ أدخل الأصناف يدوياً", { onIntent(ScanIntent.EnterManuallyClicked) }, Modifier.fillMaxWidth())
    Hint("💡 يشتغل مع أي فاتورة — مطعم، كافيه، أو أي تقسيمة\nبعد الاستخراج تقدر تضيف أو تعدل الأصناف")
}

@Composable
private fun ScanningSection() {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) { delay(2200); index++ }
    }
    ScanLoader(index)
}

@Composable
private fun ItemsSection(uiState: ScanUiState, onIntent: (ScanIntent) -> Unit) {
    val cur = currencyLabel(uiState.currency)
    SecTitle("🛒 الأصناف المستخرجة")
    if (uiState.items.isEmpty()) {
        Text("لا توجد أصناف — أضف من الأسفل", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(10.dp))
    }
    uiState.items.forEach { item -> ItemCard(item, onIntent) }
    AddItemRow(onIntent)

    SecTitle("⚙️ الرسوم الإضافية")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RateBox("خدمة %", uiState.serviceRateText, { onIntent(ScanIntent.ServiceRateChanged(it)) }, Modifier.weight(1f))
        RateBox("ضريبة VAT %", uiState.vatRateText, { onIntent(ScanIntent.VatRateChanged(it)) }, Modifier.weight(1f))
    }
    Totals(uiState, cur)
}

/** Figma "ItemCard" (web .item-card): name, gold price, remove. */
@Composable
private fun ItemCard(item: BillItem, onIntent: (ScanIntent) -> Unit) {
    ListCard {
        Text(item.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), modifier = Modifier.weight(1f))
        Text(item.price.format2(), style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold))
        DelButton { onIntent(ScanIntent.ItemRemoved(item.id)) }
    }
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
    val shape = RoundedCornerShape(11.dp)
    Column(
        modifier.clip(shape).background(AppColors.Bg3).border(BorderStroke(1.5.dp, AppColors.Border2), shape).padding(horizontal = 12.dp, vertical = 10.dp),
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

/** Figma "TotalsPreview" (web .totals-preview). */
@Composable
private fun Totals(uiState: ScanUiState, cur: String) {
    val net = uiState.items.sumOf { it.price }
    val svcRate = uiState.serviceRateText.toDoubleOrZero()
    val vatRate = uiState.vatRateText.toDoubleOrZero()
    val svc = net * svcRate / 100
    val vat = (net + svc) * vatRate / 100
    GoldPanel {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TotRow("الصافي", "${net.format2()} $cur")
            if (svcRate > 0) TotRow("خدمة ${svcRate.toInputText()}%", "${svc.format2()} $cur")
            if (vatRate > 0) TotRow("ضريبة ${vatRate.toInputText()}%", "${vat.format2()} $cur")
            TotRow("الإجمالي", "${(net + svc + vat).format2()} $cur", grand = true)
        }
    }
}

@Composable
private fun TotRow(label: String, value: String, grand: Boolean = false) {
    val style = if (grand) MaterialTheme.typography.titleMedium.copy(color = AppColors.Gold, fontSize = 16.sp) else MaterialTheme.typography.bodyMedium.copy(color = AppColors.Text2)
    Row(Modifier.fillMaxWidth().padding(top = if (grand) 6.dp else 0.dp)) {
        Text(label, style = style, modifier = Modifier.weight(1f))
        Text(value, style = style)
    }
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
