package com.billsplitter.app.core.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Rebrand: sage/apricot dark palette (Figma "Dark refined"). Names kept (Gold = primary brand colour) so feature code is untouched.
 * Mirrors design/tokens.json. Change tokens there first, then here. */
object AppColors {
    val Bg = Color(0xFF0E1412)
    val Bg2 = Color(0xFF161F1C)
    val Bg3 = Color(0xFF1E2A26)
    val Bg4 = Color(0xFF26332F)
    val Card = Color(0xFF161F1C)
    val CardHover = Color(0xFF1E2A26)
    val Border = Color(0xFF26332F)
    val Border2 = Color(0xFF30403A)
    val Gold = Color(0xFF7BC4A4)
    val Gold2 = Color(0xFFA3DBC2)
    val Text = Color(0xFFE8F0EB)
    val Text2 = Color(0xFF93A89F)
    val Text3 = Color(0xFF5E7168)
    val Green = Color(0xFF6FCF97)
    val Red = Color(0xFFE88A75)
    val Blue = Color(0xFF8FB8E0)
    val Purple = Color(0xFFB7A8E6)
    /** Deep lilac accent. */
    val PurpleDeep = Color(0xFF6C5BA8)

    /** 135deg primary gradient: primary buttons, "+" button, logo text. */
    val GoldGradient = Brush.linearGradient(listOf(Gold, Gold2))

    /** Warm apricot accent + hero surface. */
    val Accent = Color(0xFFF0A24B)
    val Hero = Color(0xFF1D3A31)

    val Avatar = listOf(
        Color(0xFFD9826B), Color(0xFF6FA3D6), Color(0xFF6FCF97), Color(0xFFE4B65C),
        Color(0xFFA995DB), Color(0xFFF0A24B), Color(0xFFD97BA6), Color(0xFF5FBFB0),
    )
}
