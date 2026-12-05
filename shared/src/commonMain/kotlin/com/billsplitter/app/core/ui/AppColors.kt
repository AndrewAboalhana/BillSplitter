package com.billsplitter.app.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

/**
 * Brand palette "قسّم الحساب — الهوية الجديدة" (Claude Design canvas): warm cream light theme, mint-on-charcoal dark theme,
 * apricot accent. Mirrors design/tokens.json. Change tokens there first, then here.
 *
 * Names are kept from v1 (Gold = primary brand colour, Bg3 = soft fill ...) so feature code stays untouched. Every property is a
 * getter that reads [isDark] (Compose snapshot state), so reading them inside a composable re-composes on theme change.
 * [AppTheme] sets [isDark] from the system setting.
 */
object AppColors {
    var isDark by mutableStateOf(true)

    private fun pick(light: Long, dark: Long) = Color(if (isDark) dark else light)

    // Surfaces (Figma: bg/default, bg/surface, bg/raised, border/default)
    val Bg get() = pick(0xFFF6F2EA, 0xFF0E1412)
    val Bg2 get() = pick(0xFFFFFFFF, 0xFF161F1C)
    val Bg3 get() = pick(0xFFEDE7DB, 0xFF1E2A26)
    val Bg4 get() = pick(0xFFEDE7DB, 0xFF1E2A26)
    val Card get() = pick(0xFFFFFFFF, 0xFF161F1C)
    val CardHover get() = pick(0xFFEDE7DB, 0xFF1E2A26)
    // Dark border is not readable from the file (the dark panel reuses the light value); derived from bg/raised.
    val Border get() = pick(0xFFE6DFD2, 0xFF26332F)
    val Border2 get() = pick(0xFFE6DFD2, 0xFF26332F)

    // Brand (brand/primary, brand/on-primary, brand/accent, brand/on-accent)
    val Gold get() = pick(0xFF2F5D50, 0xFF7BC4A4)
    val Gold2 get() = Gold
    val OnPrimary get() = pick(0xFFF6F2EA, 0xFF0E1412)
    val Accent get() = Color(0xFFF0A24B)
    val OnAccent get() = pick(0xFF1E2B2A, 0xFF0E1412)
    /** TotalCard surface (Figma fallback = brand/primary in light; dark value not defined in the file, derived). */
    val Hero get() = pick(0xFF2F5D50, 0xFF1D3A31)
    val OnHero get() = pick(0xFFF6F2EA, 0xFFE8F0EB)

    // Tints
    val Mint get() = pick(0xFFDCE9DF, 0xFF1B2C25)   // tint/sage
    val OnMint get() = Gold
    val Peach get() = pick(0xFFFBE3C6, 0xFF2E2515)  // tint/apricot
    val OnPeach get() = Text
    val Sky get() = pick(0xFFDCE8F2, 0xFF1A2733)
    val Blush get() = pick(0xFFF6DCD6, 0xFF2F1F1C)
    val Lilac get() = pick(0xFFE6E0F2, 0xFF231F33)
    val Scrim get() = Color(if (isDark) 0x99000000 else 0x73000000)

    // Text
    val Text get() = pick(0xFF1E2B2A, 0xFFE8F0EB)
    val Text2 get() = pick(0xFF5B6B68, 0xFF93A89F)
    val Text3 get() = Text2

    // Status
    val Green get() = pick(0xFF2F7D5B, 0xFF7BC4A4)
    val Red get() = pick(0xFFB5523B, 0xFFF0937D)
    val Blue get() = pick(0xFF3F6E94, 0xFF8FB8E0)
    val Purple get() = pick(0xFF7A5BA8, 0xFFB7A8E6)
    val PurpleDeep get() = Accent

    val GoldGradient: Brush get() = SolidColor(Gold)
    val LogoInk get() = pick(0xFFFFFFFF, 0xFF0E1412)

    /** Person avatars cycle the tints (Figma Avatar = tint/apricot with text/primary ink). */
    val Avatar = listOf(Color(0xFFD9826B), Color(0xFF6FA3D6), Color(0xFF6FCF97), Color(0xFFE4B65C), Color(0xFFA995DB), Color(0xFFF0A24B), Color(0xFFD97BA6), Color(0xFF5FBFB0))
    fun avatarFill(i: Int): Color = when (i % 5) { 0 -> Peach; 1 -> Sky; 2 -> Blush; 3 -> Mint; else -> Lilac }
    fun avatarInk(i: Int): Color = Text
}
