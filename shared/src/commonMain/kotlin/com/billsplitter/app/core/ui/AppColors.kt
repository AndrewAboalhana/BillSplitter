package com.billsplitter.app.core.ui

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Mirrors design/tokens.json. Change tokens there first, then here. */
object AppColors {
    val Bg = Color(0xFF0C0C18)
    val Bg2 = Color(0xFF111120)
    val Bg3 = Color(0xFF181830)
    val Bg4 = Color(0xFF1F1F38)
    val Card = Color(0x0BFFFFFF)
    val CardHover = Color(0x14FFFFFF)
    val Border = Color(0x17FFFFFF)
    val Border2 = Color(0x24FFFFFF)
    val Gold = Color(0xFFD4A853)
    val Gold2 = Color(0xFFF0C76A)
    val Text = Color(0xFFF2F2F8)
    val Text2 = Color(0xFF9898B8)
    val Text3 = Color(0xFF44445A)
    val Green = Color(0xFF4ADE80)
    val Red = Color(0xFFF87171)
    val Blue = Color(0xFF60A5FA)
    val Purple = Color(0xFFA78BFA)
    /** Web gradient purple #7c5cbf. */
    val PurpleDeep = Color(0xFF7C5CBF)

    /** 135deg gold gradient: primary buttons, "+" button, logo text. */
    val GoldGradient = Brush.linearGradient(listOf(Gold, Gold2))

    val Avatar = listOf(
        Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF22C55E), Color(0xFFEAB308),
        Color(0xFFA855F7), Color(0xFFF97316), Color(0xFFEC4899), Color(0xFF14B8A6),
    )
}
