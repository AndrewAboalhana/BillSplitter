/**
 * HomeKit — the building blocks of «بيتنا» (design "هات معاك" / "فواتير البيت"): screen frame, drawn pictures, tiles, sheets, buttons, people.
 * Everything here is stateless and reads its colours from [AppColors], so light / dark and Arabic / English come for free.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.household.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppBackdrop
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.core.ui.groupedCents
import com.billsplitter.app.core.ui.pressScale
import com.billsplitter.app.feature.household.domain.model.ArtShape
import com.billsplitter.app.feature.profile.presentation.AvatarImage
import org.jetbrains.compose.resources.decodeToImageBitmap

/* ───────── Text ───────── */

@Composable internal fun h1(): TextStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
@Composable internal fun strong(size: Int = 16): TextStyle = MaterialTheme.typography.titleMedium.copy(fontSize = size.sp, fontWeight = FontWeight.SemiBold)
@Composable internal fun sub(size: Int = 13): TextStyle = MaterialTheme.typography.bodySmall.copy(fontSize = size.sp, color = AppColors.Text2, fontWeight = FontWeight.Normal)

internal fun homeCurrency(code: String): String = if (code == "EGP" || code.isBlank()) tr("ج.م", "EGP") else code
internal fun homeMoney(cents: Long, code: String): String = "${cents.groupedCents()} ${homeCurrency(code)}"
/** "إنت أو كريم" / "كريم وسارة". */
internal fun joinNames(names: List<String>, or: Boolean = false): String = (if (or) tr(" أو ", " or ") else tr(" و", " and ")).let { last ->
    if (names.size < 3) names.joinToString(last) else tr(names.joinToString(last), names.dropLast(1).joinToString(", ") + last + names.last())
}

/* ───────── Pictures ───────── */

private class Drawn(val path: Path, val fill: Color?, val stroke: Color?, val style: Stroke?)

/** Paths are parsed once per picture and kept: the same tomato is drawn in the grid, the list and the sheets. */
private object ArtCache { val art = HashMap<List<ArtShape>, List<Drawn>>() }

private fun hex(c: String): Color? = if (c.length == 7) c.substring(1).toLongOrNull(16)?.let { Color(0xFF000000 or it) } else null

private fun parse(shapes: List<ArtShape>): List<Drawn> = ArtCache.art.getOrPut(shapes) {
    shapes.map { s ->
        Drawn(
            PathParser().parsePathString(s.path).toPath().also { if (s.evenOdd) it.fillType = PathFillType.EvenOdd },
            hex(s.fill)?.copy(alpha = s.alpha), hex(s.stroke)?.copy(alpha = s.alpha),
            if (s.stroke.isEmpty()) null else Stroke(
                s.strokeWidth, cap = if (s.round) StrokeCap.Round else StrokeCap.Butt, join = if (s.round) StrokeJoin.Round else StrokeJoin.Miter,
                pathEffect = if (s.dash.size >= 2) PathEffect.dashPathEffect(s.dash.toFloatArray()) else null,
            ),
        )
    }
}

/** What a tile shows: the drawn picture, or the photo the home took. */
internal data class Picture(val art: List<ArtShape>, val tint: String, val photo: ByteArray? = null) {
    val color: Color get() = hex(tint) ?: Color(0xFFE2AE6C)
    override fun equals(other: Any?) = other is Picture && other.tint == tint && other.photo === photo && other.art === art
    override fun hashCode() = tint.hashCode()
}

@Composable
internal fun PictureView(p: Picture, size: Dp, modifier: Modifier = Modifier) {
    val photo = remember(p.photo) { p.photo?.let { runCatching { it.decodeToImageBitmap() }.getOrNull() } }
    if (photo != null) { Image(photo, null, modifier.size(size).clip(RoundedCornerShape(size * 0.28f)), contentScale = ContentScale.Crop); return }
    val drawn = remember(p.art) { parse(p.art) }
    // Pictures are never mirrored in Arabic.
    Canvas(modifier.size(size)) {
        val k = this.size.width / 64f
        scale(k, k, pivot = Offset.Zero) { drawn.forEach { d -> d.fill?.let { drawPath(d.path, it) }; if (d.stroke != null && d.style != null) drawPath(d.path, d.stroke, style = d.style) } }
    }
}

internal fun tintBrush(c: Color): Brush = Brush.linearGradient(listOf(c.copy(alpha = 0.27f), c.copy(alpha = if (AppColors.isDark) 0.11f else 0.12f)))

/** Picture on its tinted square. */
@Composable
internal fun PictureTile(p: Picture, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.34f)).background(tintBrush(p.color)), contentAlignment = Alignment.Center) { PictureView(p, if (p.photo != null) size else size * 0.72f) }
}

/** One square of the 3-column grid; [badge] = the amount already on the list. */
@Composable
internal fun GridTile(name: String, p: Picture, modifier: Modifier = Modifier, badge: String? = null, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }; val shape = RoundedCornerShape(24.dp)
    Box(modifier.pressScale(src)) {
        Column(
            Modifier.fillMaxWidth().height(102.dp).clip(shape).background(tintBrush(p.color)).then(if (badge != null) Modifier.border(2.dp, AppColors.Select, shape) else Modifier)
                .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), role = Role.Button, onClick = onClick)
                .semantics { if (badge != null) stateDescription = tr("في الليستة، ", "On the list, ") + badge },
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            PictureView(p, 50.dp)
            Text(name, style = sub().copy(color = AppColors.Text, fontWeight = FontWeight.Medium, lineHeight = 16.sp), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
        }
        if (badge != null) Text(
            badge, style = sub(12).copy(color = AppColors.OnAction, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp), maxLines = 1,
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-7).dp).background(AppColors.Bg, CircleShape).padding(3.dp).background(AppColors.Action, CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
        )
    }
}

/** Three equal columns, not lazy: it lives inside a scrolling column and never holds more than one shelf. */
@Composable
internal fun <T> TileGrid(items: List<T>, modifier: Modifier = Modifier, tile: @Composable (T, Modifier) -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                row.forEach { tile(it, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/* ───────── Buttons ───────── */

internal enum class CtaKind { Strong, Lime, Soft, SoftDanger }

@Composable
internal fun Cta(text: String, onClick: () -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), kind: CtaKind = CtaKind.Strong, icon: AppIcon? = null, enabled: Boolean = true, leading: (@Composable () -> Unit)? = null) {
    val (bg, ink) = when (kind) {
        CtaKind.Strong -> AppColors.Strong to AppColors.OnStrong; CtaKind.Lime -> AppColors.Action to AppColors.OnAction
        CtaKind.Soft -> AppColors.Soft to AppColors.Text; CtaKind.SoftDanger -> AppColors.Soft to AppColors.Red
    }
    val src = remember { MutableInteractionSource() }
    Row(
        modifier.pressScale(src).heightIn(min = 56.dp).clip(RoundedCornerShape(20.dp)).background(bg).clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.45f).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        if (icon != null) AppIconView(icon, size = 20.dp, tint = ink)
        Text(text, style = strong().copy(color = ink), textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** 44dp white circle with an icon (back, delete, edit, steppers). [label] is read by screen readers. */
@Composable
internal fun RoundButton(icon: AppIcon, label: String, onClick: () -> Unit, size: Dp = 44.dp, radius: Dp = 99.dp, filled: Boolean = false, tint: Color? = null, flip: Boolean = false) {
    val shape = RoundedCornerShape(radius)
    Box(
        Modifier.size(size).clip(shape).background(if (filled) AppColors.Strong else AppColors.Card).then(if (filled) Modifier else Modifier.border(1.dp, AppColors.Hair, shape)).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { AppIconView(icon, if (flip) Modifier.graphicsLayer(scaleX = -1f) else Modifier, size = if (size > 50.dp) 24.dp else 20.dp, tint = tint ?: if (filled) AppColors.OnStrong else AppColors.Text) }
}

@Composable
internal fun HomeChip(text: String, selected: Boolean = false, lime: Boolean = false, onClick: () -> Unit) {
    val shape = CircleShape
    Box(
        Modifier.height(44.dp).clip(shape).background(if (lime) AppColors.Action else if (selected) AppColors.Strong else AppColors.Card).then(if (lime || selected) Modifier else Modifier.border(1.dp, AppColors.Hair, shape))
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = sub(14).copy(color = if (lime) AppColors.OnAction else if (selected) AppColors.OnStrong else AppColors.Text, fontWeight = if (lime) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1) }
}

/** Amount choice in a sheet. */
@Composable
internal fun QuickButton(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(52.dp).clip(RoundedCornerShape(17.dp)).background(if (selected) AppColors.Action else AppColors.Soft).clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 3.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = strong(14).copy(color = if (selected) AppColors.OnAction else AppColors.Text, lineHeight = 17.sp), textAlign = TextAlign.Center, maxLines = 2) }
}

@Composable
internal fun CheckCircle(on: Boolean, size: Dp = 30.dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape).then(if (on) Modifier.background(AppColors.Action) else Modifier.border(2.dp, AppColors.Track, CircleShape)), contentAlignment = Alignment.Center) {
        if (on) AppIconView(AppIcon.Check, size = size * 0.6f, tint = AppColors.OnAction, strokeWidth = 2.4f)
    }
}

@Composable
internal fun SwitchRow(title: String, on: Boolean, caption: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Switch, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp))
            if (caption != null) Text(caption, style = sub())
        }
        Box(
            Modifier.width(48.dp).height(29.dp).clip(CircleShape).background(if (on) AppColors.SwitchOn else AppColors.Track).padding(3.dp).semantics { stateDescription = if (on) tr("شغّال", "On") else tr("مقفول", "Off") },
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(23.dp).clip(CircleShape).background(Color.White)) }
    }
}

/* ───────── Cards, rows, headers ───────── */

@Composable
internal fun HomeCard(modifier: Modifier = Modifier, selected: Boolean = false, onClick: (() -> Unit)? = null, h: Dp = 16.dp, v: Dp = 14.dp, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(AppColors.Card).border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AppColors.Select else AppColors.Hair), shape)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).padding(horizontal = h, vertical = v),
        content = content,
    )
}

@Composable internal fun Line() { Box(Modifier.fillMaxWidth().height(1.dp).background(AppColors.Hair)) }

@Composable
internal fun Head(text: String, end: String? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = strong(17), modifier = Modifier.weight(1f)); if (end != null) Text(end, style = sub())
    }
}

@Composable
internal fun ProgressLine(fraction: Float, track: Color = AppColors.Track, fill: Color = Color(0xFF8CC63F)) {
    Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(track)) { Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(CircleShape).background(fill)) }
}

/* ───────── People ───────── */

internal data class Face(val id: String, val name: String, val avatarUrl: String?)

/** Same person, same colour everywhere in the home. */
private val FACES = listOf(0xFFC9B8FF to 0xFF2E2160, 0xFFF2C38B to 0xFF5A3410, 0xFF8FD6BE to 0xFF0F3D2E, 0xFFFFC9B5 to 0xFF6B2413, 0xFFA9CDEB to 0xFF17334E)

@Composable
internal fun FaceView(f: Face, size: Dp, modifier: Modifier = Modifier) {
    val (bg, ink) = FACES[(f.id.hashCode() and 0x7fffffff) % FACES.size]
    AvatarImage(f.avatarUrl, f.name, size, Color(bg), Color(ink), modifier)
}

@Composable
internal fun FaceStack(faces: List<Face>, size: Dp, max: Int = 4) {
    Row(horizontalArrangement = Arrangement.spacedBy(-(size * 0.2f))) {
        faces.take(max).forEach { FaceView(it, size, Modifier.border(1.5.dp, AppColors.Bg, CircleShape)) }
        if (faces.size > max) Box(Modifier.size(size).clip(CircleShape).background(AppColors.Soft).border(1.5.dp, AppColors.Bg, CircleShape), contentAlignment = Alignment.Center) { Text("+${faces.size - max}", style = sub(11).copy(color = AppColors.Text)) }
    }
}

/* ───────── Frame ───────── */

/** Message at the top; [action] runs from its button ("رجّعها"). */
internal data class HomeToast(val id: Int, val text: String, val caption: String? = null, val face: Face? = null, val action: String? = null)

/** Screen frame: big start-aligned title, scrolling body, floating [bar] over the end of it, toast on top. */
@Composable
internal fun HomeScaffold(
    title: String, onBack: () -> Unit, toast: HomeToast?, onToast: () -> Unit, faces: List<Face> = emptyList(), scrollKey: Any? = null,
    bar: (@Composable BoxScope.() -> Unit)? = null, barSpace: Dp = 110.dp, content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        AppBackdrop()
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), contentAlignment = Alignment.TopCenter) {
            val scroll = remember(scrollKey) { androidx.compose.foundation.ScrollState(0) }
            Column(Modifier.fillMaxSize().widthIn(max = 560.dp).verticalScroll(scroll).padding(horizontal = 20.dp).padding(top = 20.dp, bottom = if (bar != null) barSpace else 24.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RoundButton(AppIcon.ChevronLeft, tr("رجوع", "Back"), onBack, flip = true)
                    Text(title, style = h1(), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (faces.isNotEmpty()) FaceStack(faces, 32.dp)
                }
                content()
            }
            if (bar != null) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().widthIn(max = 560.dp), content = bar)
            ToastHost(toast, onToast, Modifier.align(Alignment.TopCenter))
        }
    }
}

@Composable
private fun ToastHost(toast: HomeToast?, onClick: () -> Unit, modifier: Modifier) {
    val last = remember { arrayOfNulls<HomeToast>(1) }; if (toast != null) last[0] = toast
    AnimatedVisibility(toast != null, modifier, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
        val t = last[0] ?: return@AnimatedVisibility
        Row(
            Modifier.padding(14.dp).fillMaxWidth().widthIn(max = 532.dp).clip(RoundedCornerShape(22.dp)).background(AppColors.Hero).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (t.face != null) FaceView(t.face, 34.dp)
            Column(Modifier.weight(1f)) {
                Text(t.text, style = strong(14).copy(color = AppColors.OnHero))
                if (t.caption != null) Text(t.caption, style = sub().copy(color = AppColors.HeroInk2))
            }
            if (t.action != null) Text(t.action, style = strong(14).copy(color = AppColors.Action))
        }
    }
}

@Composable
internal fun HomeBar(content: @Composable RowScope.() -> Unit) { Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 16.dp), content = content) }

/** Bottom sheet on the ground colour, grab handle, 32dp corners. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = AppColors.Bg, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = { Box(Modifier.padding(top = 14.dp, bottom = 14.dp).size(42.dp, 4.dp).clip(CircleShape).background(AppColors.Track)) },
    ) { SheetBody(content) }
}

/** Kept apart from the window so previews and picture tests can draw a sheet's content. */
@Composable
internal fun SheetBody(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 24.dp), content = content)
}

/* ───────── Fields ───────── */

@Composable
internal fun HomeField(value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, minLines: Int = 1, size: Int = 16, bold: Boolean = false, leading: AppIcon? = null, label: String = placeholder) {
    val shape = RoundedCornerShape(20.dp)
    BasicTextField(
        value, onChange, modifier.semantics { contentDescription = label }, singleLine = minLines == 1, minLines = minLines, maxLines = if (minLines == 1) 1 else 8,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = size.sp, lineHeight = (size * 1.65f).sp, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal), cursorBrush = SolidColor(AppColors.Select),
        decorationBox = { inner ->
            Row(Modifier.heightIn(min = 50.dp).clip(shape).background(AppColors.Card).border(1.dp, AppColors.Hair, shape).padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (leading != null) AppIconView(leading, size = 20.dp, tint = AppColors.Text2)
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge.copy(fontSize = size.sp, lineHeight = (size * 1.65f).sp, color = AppColors.Text2))
                    inner()
                }
            }
        },
    )
}

/** The one big number of a sheet, centred over a hairline, currency beside it. */
@Composable
internal fun BigAmount(value: String, currency: String, onChange: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(190.dp)) {
            val style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            BasicTextField(
                value, { v -> onChange(v.filter { it.isDigit() || it == '.' || it == ',' || it == '٫' }.take(9)) }, Modifier.fillMaxWidth().semantics { contentDescription = tr("المبلغ", "Amount") }, singleLine = true, textStyle = style,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), cursorBrush = SolidColor(AppColors.Select),
                decorationBox = { inner -> Box(contentAlignment = Alignment.Center) { if (value.isEmpty()) Text("0", style = style.copy(color = AppColors.Track), modifier = Modifier.fillMaxWidth()); inner() } },
            )
            Box(Modifier.fillMaxWidth().height(2.dp).background(AppColors.Hair))
        }
        Text(currency, style = sub())
    }
}
