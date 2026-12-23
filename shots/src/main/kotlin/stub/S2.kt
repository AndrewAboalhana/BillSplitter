package com.billsplitter.app.feature.profile.presentation
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.billsplitter.app.core.ui.AppColors
@Composable fun AvatarImage(url: String?, name: String, size: Dp, fill: Color = AppColors.Action, ink: Color = AppColors.OnAction, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).background(if (url != null) Color(0xFFC98B5E) else fill), contentAlignment = Alignment.Center) {
        Text(if (url != null) "" else name.trim().take(1), color = ink, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.36f).sp)
    }
}
