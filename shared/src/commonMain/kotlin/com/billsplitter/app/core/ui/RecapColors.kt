/**
 * RecapColors — palette of «قسمتك» (canvas page "قسمتك (Wrapped)"). Story pages keep the same colours in light and dark,
 * so these are fixed values, mirrored in design/tokens.json › recap.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.ui.graphics.Color

object RecapColors {
    val Lime = Color(0xFFC6F24E)
    val Forest = Color(0xFF0F3D2E)
    val Green = Color(0xFF1F8A70)
    val Paper = Color(0xFFF1F3EE)
    val Ink = Color(0xFF0E1A14)
    val Orange = Color(0xFFFF7A45)
    val Lilac = Color(0xFFC9B8FF)
    val Sky = Color(0xFFBFE0FF)
    /** Pro ground. */
    val Night = Color(0xFF06140E)
    val NightText = Color(0xFFB9CBC1)
    val NightLine = Color(0xFF2C5E4A)
    val NightDot = Color(0xFF3E5A4D)
    val NightRing = Color(0xFF49665A)
    val NightTable = Color(0xFF12382A)
    val NightTile = Color(0xFF0F2A1F)
    val SkyRing = Color(0xFF5C7F9E)
    val Extrude = Color(0xFF14523E)
    val ExtrudeEdge = Color(0xFF0A2A1F)
    val ReceiptA = Color(0xFFDCE6DF)
    val ReceiptB = Color(0xFFC4D3CA)
    /** Foil stops; the last equals the first so the moving gradient has no seam. */
    val Foil = listOf(
        Color(0xFFC6F24E), Color(0xFFF6FFD8), Color(0xFF86E8C8), Color(0xFFA9D6FF),
        Color(0xFFD8BEFF), Color(0xFFFFE59A), Color(0xFFC6F24E),
    )
    /** Small accents picked out of the foil. */
    val Glints = listOf(Color(0xFFC6F24E), Color(0xFFE9FFAE), Color(0xFF86E8C8), Color(0xFFA9D6FF), Color(0xFFD8BEFF), Color(0xFFFFE59A))
    val Seats = listOf(Lime, Orange, Lilac, Sky, Color(0xFFFFE59A), Color(0xFF86E8C8))
}
