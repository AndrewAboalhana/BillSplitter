package com.billsplitter.app.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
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
import com.billsplitter.app.generated.resources.readex_bold
import com.billsplitter.app.generated.resources.readex_medium
import com.billsplitter.app.generated.resources.readex_regular
import com.billsplitter.app.generated.resources.readex_semibold
import org.jetbrains.compose.resources.Font

/** Readex Pro (SIL OFL), static 400/500/600/700 instances of the Google Fonts variable file. */
@Composable
fun appFontFamily(): FontFamily = FontFamily(
    Font(Res.font.readex_regular, FontWeight.Normal),
    Font(Res.font.readex_medium, FontWeight.Medium),
    Font(Res.font.readex_semibold, FontWeight.SemiBold),
    Font(Res.font.readex_bold, FontWeight.Bold),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val font = appFontFamily()
    val dark = isSystemInDarkTheme()
    AppColors.isDark = dark
    val base = TextStyle(fontFamily = font, color = AppColors.Text)
    // Type scale from the new identity: big numbers 700, titles 600, body 400/500.
    val typography = Typography(
        headlineLarge = base.copy(fontSize = 40.sp, fontWeight = FontWeight.Bold),   // Amount
        headlineMedium = base.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),  // Screen title / wordmark
        headlineSmall = base.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),   // AmountSm
        titleLarge = base.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),  // TitleLg
        titleMedium = base.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),  // Title / names
        bodyLarge = base.copy(fontSize = 15.sp),                                     // Input
        bodyMedium = base.copy(fontSize = 14.sp),                                    // BodySm
        bodySmall = base.copy(fontSize = 13.sp, color = AppColors.Text2),            // Small
        labelLarge = base.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),  // Section / buttons
        labelMedium = base.copy(fontSize = 12.sp, color = AppColors.Text2),          // Caption
        labelSmall = base.copy(fontSize = 11.sp, color = AppColors.Text2),           // Micro
    )
    val colors = if (dark) {
        darkColorScheme(
            primary = AppColors.Gold, onPrimary = AppColors.Bg,
            background = AppColors.Bg, onBackground = AppColors.Text,
            surface = AppColors.Bg2, onSurface = AppColors.Text,
            surfaceVariant = AppColors.Bg3, onSurfaceVariant = AppColors.Text2,
            error = AppColors.Red, outline = AppColors.Border2,
        )
    } else {
        lightColorScheme(
            primary = AppColors.Gold, onPrimary = AppColors.Bg,
            background = AppColors.Bg, onBackground = AppColors.Text,
            surface = AppColors.Bg2, onSurface = AppColors.Text,
            surfaceVariant = AppColors.Bg3, onSurfaceVariant = AppColors.Text2,
            error = AppColors.Red, outline = AppColors.Border2,
        )
    }
    // The app is Arabic-first: force RTL regardless of device locale.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = colors, typography = typography) {
            Box(Modifier.fillMaxSize().background(AppColors.Bg)) { content() }
        }
    }
}
