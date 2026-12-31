/**
 * AppColors
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor

/**
 * Brand palette "Split — New Identity" (Claude Design canvas): forest + lime on a mist ground, teal = owed, coral = owe. Mirrors design/tokens.json. Change tokens there first, then here.
 *
 * Names are kept from v1 (Gold = primary brand colour, Bg3 = soft fill ...) so feature code stays untouched. Every property is a
 * getter that reads [isDark] (Compose snapshot state), so reading them inside a composable re-composes on theme change.
 * [AppTheme] sets [isDark] from the system setting.
 */
object AppColors {
    var isDark by mutableStateOf(true)

    private fun pick(light: Long, dark: Long) = Color(if (isDark) dark else light)

    // Surfaces (mist ground, white cards; deep green-black in dark)
    val Bg get() = pick(0xFFF1F3EE, 0xFF0B1511)
    val Bg2 get() = pick(0xFFFFFFFF, 0xFF14211B)
    val Bg3 get() = pick(0xFFE4E8E1, 0xFF1C2E25)
    val Bg4 get() = pick(0xFFE4E8E1, 0xFF1C2E25)
    val Card get() = pick(0xFFFFFFFF, 0xFF14211B)
    val CardHover get() = pick(0xFFEEF0EB, 0xFF1C2E25)
    val Border get() = pick(0xFFDDE2D9, 0xFF24372D)
    val Border2 get() = pick(0xFFDDE2D9, 0xFF24372D)
    /** Card outline: none on the light mist ground (cards are white), hairline in dark. */
    val CardBorder get() = pick(0x00000000, 0xFF24372D)

    // Brand. Gold = brand ink (forest on light, lime on dark): text, icons, borders, selection.
    val Gold get() = pick(0xFF0F3D2E, 0xFFC6F24E)
    val Gold2 get() = Gold
    val OnPrimary get() = pick(0xFFF1F3EE, 0xFF0F3D2E)
    /** Primary action fill (lime in both themes) + its ink. Used by GoldButton / AddButton / progress. */
    val Action get() = Color(0xFFC6F24E)
    val OnAction get() = Color(0xFF0F3D2E)
    val Accent get() = pick(0xFF1F8A70, 0xFF4CC39F)
    val OnAccent get() = pick(0xFFFFFFFF, 0xFF0B1511)
    /** Hero cards (balance, totals): forest in both themes. */
    val Hero get() = pick(0xFF0F3D2E, 0xFF123A2C)
    val OnHero get() = Color(0xFFF1F3EE)

    // Tints
    val Mint get() = pick(0xFFE3F3EC, 0xFF16302A)
    val OnMint get() = pick(0xFF14664F, 0xFF8FE0C2)
    val Peach get() = pick(0xFFFBE7E1, 0xFF3A1F18)
    val OnPeach get() = pick(0xFFA3361F, 0xFFFFB59F)
    val Sky get() = pick(0xFFE6ECF7, 0xFF1A2733)
    val Blush get() = pick(0xFFFBE7E1, 0xFF3A1F18)
    val Lilac get() = pick(0xFFEEF0EB, 0xFF22302A)
    val Scrim get() = Color(if (isDark) 0x99000000 else 0x730E1A14)

    // Text
    val Text get() = pick(0xFF0E1A14, 0xFFEEF3EE)
    val Text2 get() = pick(0xFF5E6B63, 0xFF9AAAA1)
    val Text3 get() = Text2

    // Status: teal = owed to you, coral = you owe
    val Green get() = pick(0xFF1F8A70, 0xFF4CC39F)
    val Red get() = pick(0xFFC2462B, 0xFFFF8F73)
    val Blue get() = pick(0xFF2B4C7E, 0xFF8FB8E0)
    val Purple get() = pick(0xFF5B4A9E, 0xFFB7A8E6)
    val PurpleDeep get() = Accent

    /** Category colours in «تحليلك», biggest first (lime can't be seen on white, so light starts with forest). */
    val Chart get() = if (isDark) listOf(Color(0xFFC6F24E), Color(0xFF4CC39F), Color(0xFFC9B8FF), Color(0xFFFF9A70)) else listOf(Color(0xFF0F3D2E), Color(0xFF2FA384), Color(0xFF9A86E8), Color(0xFFFF7A45))
    val ChartRest get() = pick(0xFFB4BDB3, 0xFF5E7167)
    /** Secondary ink, comparison line and base line on the hero. */
    val HeroInk2 get() = Color(0xFFB5CFC3)
    val HeroOwe get() = Color(0xFFFFB59F)
    val HeroLine get() = Color(0xFF7FA596)
    val HeroAxis get() = Color(0xFF2C5A47)

    val GoldGradient: Brush get() = SolidColor(Action)
    /** «بيتنا»: the strong button (ink on the ground), selection line, soft button, switch track, late text. */
    val Strong get() = pick(0xFF10201A, 0xFFF1F3EC)
    val OnStrong get() = pick(0xFFF6F5EF, 0xFF0B1511)
    val Select get() = pick(0xFF14694F, 0xFFC6F24E)
    val Soft get() = pick(0xFFE6EAE1, 0xFF1E3027)
    val Track get() = pick(0x2910201A, 0x2EFFFFFF)
    val SwitchOn get() = Color(0xFF2FA384)
    val Hair get() = pick(0x1C10201A, 0x1AFFFFFF)
    val LogoInk get() = Color(0xFF0F3D2E)

    /** Pro profile ground (follows the theme; canvas "Profile — Pro" is the dark variant). */
    val ProGround get() = pick(0xFFF1F3EE, 0xFF0A2A1F)
    val ProGlow get() = Color(if (isDark) 0x731F8A70 else 0x331F8A70)
    val ProInk get() = Text
    val ProInk2 get() = Text2
    val ProSurface get() = pick(0xFFFFFFFF, 0x0DFFFFFF)
    val ProLine get() = pick(0xFFE4E8E1, 0x1FFFFFFF)
    /** Inside the Pro member card (always dark, whatever the theme). */
    val CardInk get() = Color(0xFFF1F3EE)
    val CardInk2 get() = Color(0xA6F1F3EE)
    val CardLine get() = Color(0x1FFFFFFF)
    val CardDeep get() = Color(0xFF0A2A1F)

    val Avatar = listOf(Color(0xFFC6F24E), Color(0xFF8FE0C2), Color(0xFFFFB59F), Color(0xFF8FB8E0), Color(0xFFDDE2D9))
    fun avatarFill(i: Int): Color = when (i % 5) { 0 -> Mint; 1 -> Peach; 2 -> Sky; 3 -> Lilac; else -> Bg3 }
    fun avatarInk(i: Int): Color = when (i % 5) { 0 -> OnMint; 1 -> OnPeach; 2 -> Blue; else -> Text }
}
