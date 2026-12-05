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

    // Surfaces
    val Bg get() = pick(0xFFF6F2EA, 0xFF121917)
    val Bg2 get() = pick(0xFFFFFFFF, 0xFF1B2623)
    val Bg3 get() = pick(0xFFEFE9DC, 0xFF23312D)
    val Bg4 get() = pick(0xFFE6DFD2, 0xFF2C3B37)
    val Card get() = pick(0xFFFFFFFF, 0xFF1B2623)
    val CardHover get() = pick(0xFFF3EEE3, 0xFF23312D)
    val Border get() = pick(0xFFE6DFD2, 0xFF2C3B37)
    val Border2 get() = pick(0xFFC9BFAE, 0xFF3A4C47)

    // Brand
    /** Primary: forest green (light) / mint (dark). Text on top of it = [Bg]. */
    val Gold get() = pick(0xFF2F5D50, 0xFF8CCDB0)
    val Gold2 get() = pick(0xFF3C7364, 0xFFA9DCC5)
    /** Apricot accent (same in both themes). */
    val Accent get() = Color(0xFFF0A24B)
    /** Big hero card surface. */
    val Hero get() = pick(0xFF2F5D50, 0xFF1D3A31)
    /** Text/icons on [Hero]. */
    val OnHero get() = pick(0xFFF6F2EA, 0xFFEAF1EC)
    /** Soft mint card (the big total). */
    val Mint get() = pick(0xFFDCE9DF, 0xFF1D3A31)
    val OnMint get() = pick(0xFF3C5A4E, 0xFF9DB0A8)
    /** Soft apricot card. */
    val Peach get() = pick(0xFFFBE3C6, 0xFF3A2D1A)
    val OnPeach get() = pick(0xFF6B4A1E, 0xFFE9C48F)

    // Text
    val Text get() = pick(0xFF1E2B2A, 0xFFEAF1EC)
    val Text2 get() = pick(0xFF5B6B68, 0xFF9DB0A8)
    val Text3 get() = pick(0xFF8A9894, 0xFF6C7F78)

    // Semantic
    /** "ليك" (you are owed). */
    val Green get() = pick(0xFF2F7D5B, 0xFF7FD1A5)
    /** "عليك" (you owe) and errors. */
    val Red get() = pick(0xFFB5523B, 0xFFE39A84)
    val Blue get() = pick(0xFF3F6E94, 0xFF8FB8E0)
    val Purple get() = pick(0xFF7A5BA8, 0xFFB7A8E6)
    /** Kept for old gradients; now the apricot accent. */
    val PurpleDeep get() = Accent

    /** Flat now (the identity avoids gradients); kept as a Brush so old call sites compile. */
    val GoldGradient: Brush get() = SolidColor(Gold)

    /** Ink on the logo's receipt lines. */
    val LogoInk get() = pick(0xFFFFFFFF, 0xFF121917)

    /** Person colours. Light: pastel fills with ink text. Dark: saturated colour at low alpha. */
    val Avatar = listOf(
        Color(0xFFD9826B), Color(0xFF6FA3D6), Color(0xFF6FCF97), Color(0xFFE4B65C),
        Color(0xFFA995DB), Color(0xFFF0A24B), Color(0xFFD97BA6), Color(0xFF5FBFB0),
    )
    private val pastel = listOf(
        Color(0xFFFBE3C6), Color(0xFFDCE8F2), Color(0xFFF6DCD6), Color(0xFFDCE9DF),
        Color(0xFFE6DEF4), Color(0xFFFBE3C6), Color(0xFFF6DCE8), Color(0xFFD6EEEA),
    )
    fun avatarFill(i: Int): Color = if (isDark) Avatar[i % Avatar.size].copy(alpha = 0.22f) else pastel[i % pastel.size]
    fun avatarInk(i: Int): Color = if (isDark) Avatar[i % Avatar.size] else Text
}
