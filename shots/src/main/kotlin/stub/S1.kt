package com.billsplitter.app.core.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.*
import com.billsplitter.app.core.i18n.I18n
import com.billsplitter.app.feature.settings.domain.model.ThemeMode
import java.io.File
private fun f(n: String, w: FontWeight) = Font(File("../shared/src/commonMain/composeResources/font/readex_$n.ttf"), w)
private val fam = FontFamily(f("regular", FontWeight.Normal), f("medium", FontWeight.Medium), f("semibold", FontWeight.SemiBold), f("bold", FontWeight.Bold))
@Composable fun appFontFamily(): FontFamily = fam
@Composable fun AppTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val base = TextStyle(fontFamily = fam, color = AppColors.Text)
    val typography = Typography(
        displayLarge = base.copy(fontSize = 52.sp, lineHeight = 62.sp, fontWeight = FontWeight.Bold),    // Number/XL
        headlineLarge = base.copy(fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold),   // Number/L
        headlineMedium = base.copy(fontSize = 28.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold), // Title/L
        headlineSmall = base.copy(fontSize = 20.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),  // Title/M
        titleLarge = base.copy(fontSize = 20.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),     // Title/M
        titleMedium = base.copy(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),      // Label/M
        bodyLarge = base.copy(fontSize = 15.sp, lineHeight = 24.sp),                                        // Body/M (inputs)
        bodyMedium = base.copy(fontSize = 15.sp, lineHeight = 24.sp),                                       // Body/M
        bodySmall = base.copy(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = AppColors.Text2), // Caption
        labelLarge = base.copy(fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),     // Button
        labelMedium = base.copy(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = AppColors.Text2), // Caption
        labelSmall = base.copy(fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = AppColors.Text2),
    )
    CompositionLocalProvider(LocalLayoutDirection provides if (I18n.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = if (AppColors.isDark) darkColorScheme() else lightColorScheme(), typography = typography) {
            CompositionLocalProvider(LocalContentColor provides AppColors.Text) { Box(Modifier.fillMaxSize().background(AppColors.Bg)) { content() } } } }
}
