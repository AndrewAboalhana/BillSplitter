package com.billsplitter.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import com.billsplitter.app.generated.resources.Res
import com.billsplitter.app.generated.resources.cairo_bold
import com.billsplitter.app.generated.resources.cairo_regular
import com.billsplitter.app.generated.resources.cairo_semibold
import org.jetbrains.compose.resources.Font

@Composable
fun cairoFamily(): FontFamily = FontFamily(
    Font(Res.font.cairo_regular, FontWeight.Normal),
    Font(Res.font.cairo_semibold, FontWeight.SemiBold),
    Font(Res.font.cairo_bold, FontWeight.Bold),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val cairo = cairoFamily()
    val base = TextStyle(fontFamily = cairo, color = AppColors.Text)
    // Sizes mirror the web CSS / Figma text styles (Black & ExtraBold map to Bold: only 3 Cairo weights are bundled).
    val typography = Typography(
        headlineLarge = base.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),   // Amount
        headlineMedium = base.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),  // Logo
        headlineSmall = base.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),   // AmountSm
        titleLarge = base.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold),      // TitleLg
        titleMedium = base.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),     // Title / names
        bodyLarge = base.copy(fontSize = 14.sp),                                     // Input
        bodyMedium = base.copy(fontSize = 13.sp),                                    // BodySm
        bodySmall = base.copy(fontSize = 12.sp, color = AppColors.Text2),            // Small
        labelLarge = base.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),      // Section / buttons
        labelMedium = base.copy(fontSize = 11.sp, color = AppColors.Text2),          // Caption
        labelSmall = base.copy(fontSize = 10.sp, color = AppColors.Text2),           // Micro
    )
    val colors = darkColorScheme(
        primary = AppColors.Gold, onPrimary = AppColors.Bg,
        background = AppColors.Bg, onBackground = AppColors.Text,
        surface = AppColors.Bg2, onSurface = AppColors.Text,
        surfaceVariant = AppColors.Bg3, onSurfaceVariant = AppColors.Text2,
        error = AppColors.Red, outline = AppColors.Border2,
    )
    // The app is Arabic-first: force RTL regardless of device locale.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, typography = typography) {
            Box(Modifier.fillMaxSize().background(AppColors.Bg)) { content() }
        }
    }
}
