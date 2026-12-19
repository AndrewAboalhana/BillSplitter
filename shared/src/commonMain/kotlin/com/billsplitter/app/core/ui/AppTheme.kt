/**
 * AppTheme
 *
 * Created by Andrew Abo Alhana — AA
 */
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
import com.billsplitter.app.feature.settings.domain.model.ThemeMode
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
fun AppTheme(mode: ThemeMode = ThemeMode.System, content: @Composable () -> Unit) {
    val font = appFontFamily()
    val dark = when (mode) { ThemeMode.System -> isSystemInDarkTheme(); ThemeMode.Light -> false; ThemeMode.Dark -> true }
    AppColors.isDark = dark
    val base = TextStyle(fontFamily = font, color = AppColors.Text)
    // Type scale from the new identity: big numbers 700, titles 600, body 400/500.
    // Figma text styles: Number/XL 52, Number/L 40, Title/L 28, Title/M 20, Body/L 17, Body/M 15, Label/M 15, Caption 13, Button 17.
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
    val colors = if (dark) {
        darkColorScheme(
            primary = AppColors.Gold, onPrimary = AppColors.OnPrimary,
            background = AppColors.Bg, onBackground = AppColors.Text,
            surface = AppColors.Bg2, onSurface = AppColors.Text,
            surfaceVariant = AppColors.Bg3, onSurfaceVariant = AppColors.Text2,
            error = AppColors.Red, outline = AppColors.Border2,
        )
    } else {
        lightColorScheme(
            primary = AppColors.Gold, onPrimary = AppColors.OnPrimary,
            background = AppColors.Bg, onBackground = AppColors.Text,
            surface = AppColors.Bg2, onSurface = AppColors.Text,
            surfaceVariant = AppColors.Bg3, onSurfaceVariant = AppColors.Text2,
            error = AppColors.Red, outline = AppColors.Border2,
        )
    }
    // Direction follows the in-app language (not the device locale): Arabic = RTL, English = LTR.
    CompositionLocalProvider(LocalLayoutDirection provides if (com.billsplitter.app.core.i18n.I18n.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = colors, typography = typography) {
            // Text/Icon without an explicit color use LocalContentColor, which Material defaults to black:
            // invisible on the dark theme. Point it at the theme's text color (follows dark/light).
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides AppColors.Text) {
                Box(Modifier.fillMaxSize().background(AppColors.Bg)) { content() }
            }
        }
    }
}
