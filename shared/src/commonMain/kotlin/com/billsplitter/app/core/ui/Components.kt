/**
 * Components
 *
 * Created by Andrew Abo Alhana — AA
 */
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

/** Figma Button/Primary: pill, brand/primary, 17 semibold. */
@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier
            .pressScale(src)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(999.dp))
            .background(AppColors.Action)
            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.OnAction), textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Figma Button/Secondary: pill, surface + 1dp border. */
@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val src = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        modifier
            .pressScale(src)
            .clip(RoundedCornerShape(999.dp))
            .background(AppColors.Card)
            .border(BorderStroke(1.dp, AppColors.Border), RoundedCornerShape(999.dp))
            .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Text), textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Figma Button/Accent: pill, brand/accent. */
@Composable
fun AccentButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(999.dp)).background(AppColors.Accent).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.OnAccent), textAlign = TextAlign.Center) }
}

/** Figma Button/Ghost: pill, tint/sage + primary text. */
@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(999.dp)).background(AppColors.Mint).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge.copy(color = AppColors.Gold), textAlign = TextAlign.Center, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
}

/** Small pill for use inside a row next to text (keeps the text column from being squeezed on narrow phones). */
@Composable
fun CompactButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(999.dp)).background(AppColors.Mint).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.bodySmall.copy(color = AppColors.Gold, fontWeight = FontWeight.SemiBold), maxLines = 1) }
}

/** Round button used in the header and the sheet (web .settings-btn / .modal-close). */
@Composable
fun CircleIconButton(icon: String, onClick: () -> Unit, size: Int = 36) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(AppColors.Card)
            .border(BorderStroke(1.dp, AppColors.Border), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(icon, fontSize = (size / 2.2f).sp, color = AppColors.Text) }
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
        Modifier.size(48.dp).clip(CircleShape).background(AppColors.Action).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { AppIconView(AppIcon.Plus, size = 22.dp, tint = AppColors.OnAction) }
}

/* ───────── Cards & text ───────── */

@Composable
fun AppCard(modifier: Modifier = Modifier, radius: Int = 24, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.CardBorder), shape).padding(20.dp),
        content = content,
    )
}

/** Single-row list card (web .item-card / .person-card). */
@Composable
fun ListCard(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(1.dp, AppColors.CardBorder), shape)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Section title (web .sec-title). */
@Composable
fun SecTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = modifier.fillMaxWidth().padding(top = 6.dp))
}

/** Tip box (web .hint). */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(AppColors.Sky).padding(16.dp)) {
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth())
    }
}

/** Figma TotalCard when [strong] (hero surface, radius 32, 24 padding); soft raised panel otherwise. */
@Composable
fun GoldPanel(modifier: Modifier = Modifier, radius: Int = 32, strong: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius.dp)
    Column(
        modifier.fillMaxWidth().clip(shape)
            .background(if (strong) AppColors.Hero else AppColors.Bg3)
            .padding(24.dp),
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
    isError: Boolean = false,
    readOnly: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.onFocusChanged { focused = it.isFocused },
        singleLine = true,
        readOnly = readOnly,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = textAlign),
        cursorBrush = SolidColor(AppColors.Gold),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().clip(shape).background(AppColors.Card)
                    .border(BorderStroke(if (focused || isError) 2.dp else 1.dp, if (isError) AppColors.Red else if (focused) AppColors.Gold else AppColors.Border), shape)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            style = MaterialTheme.typography.bodyLarge.copy(color = AppColors.Text2, textAlign = textAlign),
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

/** Avatar: initial/emoji on the person's pastel colour. */
@Composable
fun Avatar(emoji: String, colorIndex: Int, size: Int = 44) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(AppColors.avatarFill(colorIndex)), contentAlignment = Alignment.Center) {
        Text(emoji, fontSize = (size / 2.9f).sp, fontWeight = FontWeight.Medium, color = AppColors.avatarInk(colorIndex))
    }
}

/** Figma "PChip": person toggle on an item (web .pchip). */
@Composable
fun PersonChip(emoji: String, name: String, colorIndex: Int, selected: Boolean, onClick: () -> Unit) {
    val c = AppColors.avatarInk(colorIndex)
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier.clip(shape)
            .background(if (selected) AppColors.avatarFill(colorIndex) else Color.Transparent)
            .then(if (selected) Modifier else Modifier.border(BorderStroke(1.dp, AppColors.Text3), shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(emoji, fontSize = 14.sp)
        Text(name + if (selected) " ✓" else "", style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = if (selected) AppColors.Text else AppColors.Text2))
    }
}

fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)
