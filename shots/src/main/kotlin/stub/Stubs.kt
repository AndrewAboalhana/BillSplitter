package com.billsplitter.app.core.ui
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.*
@Composable fun SplitCard(modifier: Modifier = Modifier, padding: Dp = 16.dp, gap: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(AppColors.Card).padding(padding), Arrangement.spacedBy(gap), content = content)
@Composable fun SplitLoader(label: String = "", modifier: Modifier = Modifier) {}
