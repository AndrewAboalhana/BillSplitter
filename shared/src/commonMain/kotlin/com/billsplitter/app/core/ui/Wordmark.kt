/**
 * Wordmark — the "split." logotype from the canvas: lowercase "split" in bold with a coloured full stop
 * (lime on forest backgrounds, teal on light ones), tight letter spacing, always laid out LTR.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.core.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

@Composable
fun Wordmark(size: TextUnit, color: Color, dotColor: Color, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            buildAnnotatedString {
                append("split")
                withStyle(SpanStyle(color = dotColor)) { append(".") }
            },
            style = MaterialTheme.typography.headlineLarge.copy(fontSize = size, color = color, fontWeight = FontWeight.Bold, letterSpacing = (-0.03).em),
            modifier = modifier,
        )
    }
}
