package com.billsplitter.app.core.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ───────── Buttons ───────── */

/** Figma "Button / Primary" (web .btn-p). */
@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(13.dp))
            .background(AppColors.GoldGradient)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Bg), textAlign = TextAlign.Center)
    }
}

/** Figma "Button / Secondary" (web .btn-s). */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(13.dp))
            .background(AppColors.Bg3)
            .border(BorderStroke(1.dp, AppColors.Border2), RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text2), textAlign = TextAlign.Center)
    }
}

/** Round button used in the header and the sheet (web .settings-btn / .modal-close). */
@Composable
fun CircleIconButton(icon: String, onClick: () -> Unit, size: Int = 36) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(AppColors.Bg3)
            .border(BorderStroke(1.dp, AppColors.Border2), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(icon, fontSize = (size / 2.2f).sp, color = AppColors.Text2) }
}

/** Red ✕ remove button (web .item-del / .pdel). */
@Composable
fun DelButton(onClick: () -> Unit) {
    Box(
        Modifier.size(26.dp).clip(CircleShape).background(AppColors.Red.copy(alpha = 0.1f))
            .border(BorderStroke(1.dp, AppColors.Red.copy(alpha = 0.2f)), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("✕", fontSize = 12.sp, color = AppColors.Red) }
}

/** Gold "+" square (web .btn-add). */
@Composable
fun AddButton(onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)).background(AppColors.GoldGradient).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.Bg) }
}

/* ───────── Cards & text ───────── */

@Composable
fun AppCard(modifier: Modifier = Modifier, radius: Int = 16, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.Border), shape).padding(15.dp),
        content = content,
    )
}

/** Single-row list card (web .item-card / .person-card). */
@Composable
fun ListCard(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.Border), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** Section title (web .sec-title). */
@Composable
fun SecTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text), modifier = modifier.fillMaxWidth().padding(top = 2.dp))
}

/** Tip box (web .hint). */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AppColors.Bg3).padding(horizontal = 13.dp, vertical = 11.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall.copy(lineHeight = 21.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** Gold-tinted gradient panel (web .totals-preview / .key-section / .grand-card). */
@Composable
fun GoldPanel(modifier: Modifier = Modifier, radius: Int = 14, strong: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    val a = if (strong) 0.13f else 0.08f
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(AppColors.Gold.copy(alpha = a), AppColors.PurpleDeep.copy(alpha = a * 0.62f))))
            .border(BorderStroke(1.dp, AppColors.Gold.copy(alpha = if (strong) 0.28f else 0.18f)), shape)
            .padding(14.dp),
        content = content,
    )
}

/* ───────── Input ───────── */

/** Figma "Field" (web .inp): bg3, 1.5dp border, radius 11, gold border when focused. */
@Composable
fun AppField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textAlign: TextAlign = TextAlign.Start,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(11.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = textAlign),
        cursorBrush = SolidColor(AppColors.Gold),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().clip(shape).background(AppColors.Bg3)
                    .border(BorderStroke(1.5.dp, if (focused) AppColors.Gold else AppColors.Border2), shape)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.Text3, textAlign = textAlign),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/* ───────── People ───────── */

/** Figma "Avatar": emoji on a 14% tint of the person's color. */
@Composable
fun Avatar(emoji: String, colorIndex: Int, size: Int = 38) {
    val c = AppColors.Avatar[colorIndex % AppColors.Avatar.size]
    Box(Modifier.size(size.dp).clip(CircleShape).background(c.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
        Text(emoji, fontSize = (size / 2).sp)
    }
}

/** Figma "PChip": person toggle on an item (web .pchip). */
@Composable
fun PersonChip(emoji: String, name: String, colorIndex: Int, selected: Boolean, onClick: () -> Unit) {
    val c = AppColors.Avatar[colorIndex % AppColors.Avatar.size]
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.clip(shape)
            .background(if (selected) c.copy(alpha = 0.14f) else Color.Transparent)
            .border(BorderStroke(1.5.dp, if (selected) c else AppColors.Border2), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(emoji, fontSize = 13.sp)
        Text(name + if (selected) " ✓" else "", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, color = if (selected) c else AppColors.Text2))
    }
}

fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)
