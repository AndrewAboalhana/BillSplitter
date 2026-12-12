/**
 * GroupIcons — the four group icons from the canvas "New group" picker, each with its fixed tile tint:
 * sparkle (mint), home (peach), receipt (grey), activity (blue). [key] is what the backend stores in `groups.icon`.
 * Every group tile (Home, Groups list, New group picker) draws through [GroupIconTile] so they always match.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class GroupIcon(val key: String, val icon: AppIcon) {
    Sparkle("sparkle", AppIcon.Sparkle),
    Home("home", AppIcon.Home),
    Receipt("receipt", AppIcon.Receipt),
    Activity("activity", AppIcon.Activity);

    val tint: Pair<Color, Color>
        @Composable get() = when (this) {
            Sparkle -> AppColors.Mint to AppColors.OnMint
            Home -> AppColors.Peach to AppColors.OnPeach
            Receipt -> AppColors.Bg3 to AppColors.Text2
            Activity -> Color(0xFFE6ECF7) to Color(0xFF2B4C7E)
        }

    companion object {
        fun of(key: String?): GroupIcon = entries.firstOrNull { it.key == key } ?: Sparkle
    }
}

/** Tinted square tile for a group icon (default 52dp / 18dp radius like the canvas). */
@Composable
fun GroupIconTile(icon: GroupIcon, modifier: Modifier = Modifier, size: Dp = 52.dp, iconSize: Dp = 24.dp) {
    val (bg, fg) = icon.tint
    IconTile(icon.icon, bg, fg, size = size, iconSize = iconSize, modifier = modifier)
}
