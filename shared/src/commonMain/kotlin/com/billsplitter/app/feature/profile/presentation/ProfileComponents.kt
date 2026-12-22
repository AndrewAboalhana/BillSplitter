/**
 * ProfileComponents — shared pieces of the profile screens (canvas "Split — New Identity" › Profile):
 * network avatar with the Pro level ring, the "PRO MEMBER" card, stat cells and badge tiles.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.profile.presentation

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.feature.profile.domain.model.Badge
import com.billsplitter.app.feature.profile.domain.model.ProfileAccent
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import kotlinx.coroutines.CancellationException
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.koin.compose.koinInject

/** Decoded avatars by URL (the URL carries the version, so a new upload is a new key). */
private val avatarCache = mutableMapOf<String, ImageBitmap>()

@Composable
fun AvatarImage(url: String?, name: String, size: Dp, fill: Color = AppColors.Action, ink: Color = AppColors.OnAction, modifier: Modifier = Modifier) {
    val http = koinInject<HttpClient>()
    val bitmap by produceState(url?.let { avatarCache[it] }, url) {
        if (url == null || value != null) return@produceState
        value = try {
            http.get(url).bodyAsBytes().decodeToImageBitmap().also { avatarCache[url] = it }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
    }
    Box(modifier.size(size).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        val b = bitmap
        if (b != null) Image(b, contentDescription = name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(name.trim().take(1).ifEmpty { "؟" }, color = ink, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.36f).sp)
    }
}

/** Avatar inside the lime level ring with the "Lv N" pill under it (Pro). */
@Composable
fun LevelAvatar(url: String?, name: String, level: Int, progress: Float, size: Dp = 84.dp) {
    Box(Modifier.size(size + 8.dp), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 5.dp.toPx()
                val arc = Size(this.size.width - w, this.size.height - w)
                val tl = Offset(w / 2, w / 2)
                drawArc(Color(0x1FFFFFFF), 0f, 360f, false, tl, arc, style = Stroke(w))
                drawArc(AppColors.Action, -90f, 360f * progress.coerceIn(0.04f, 1f), false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
            }
            AvatarImage(url, name, size * 0.78f)
        }
        Text(
            "Lv $level",
            Modifier.align(Alignment.BottomCenter).clip(CircleShape).background(AppColors.CardDeep)
                .border(1.5.dp, AppColors.Action, CircleShape).padding(horizontal = 8.dp, vertical = 1.dp),
            color = AppColors.Action, fontSize = 10.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun ProPill(modifier: Modifier = Modifier, label: String = "PRO MEMBER") {
    Text(
        "👑 $label", modifier.clip(CircleShape).background(AppColors.Action).padding(horizontal = 11.dp, vertical = 5.dp),
        color = AppColors.OnAction, fontSize = 11.sp, fontWeight = FontWeight.Bold,
    )
}

/** The Pro membership card: accent ground, lime hairline, glow blobs and a slow shine sweep. */
@Composable
fun ProMemberCard(accent: ProfileAccent, modifier: Modifier = Modifier, shine: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val sweep = if (shine) {
        val t = rememberInfiniteTransition()
        t.animateFloat(-0.4f, 1.4f, infiniteRepeatable(tween(4500, easing = LinearEasing), RepeatMode.Restart)).value
    } else -1f
    Box(modifier.fillMaxWidth().clip(shape).background(Color(accent.card)).border(1.5.dp, AppColors.Action.copy(alpha = 0.55f), shape)) {
        Box(Modifier.matchParentSize()) {
            Box(Modifier.size(180.dp).offset((-30).dp, 140.dp).clip(CircleShape).background(Color(accent.glow).copy(alpha = 0.6f)))
            Box(Modifier.width(30.dp).height(200.dp).offset(200.dp, (-30).dp).rotate(24f).clip(RoundedCornerShape(15.dp)).background(AppColors.Action.copy(alpha = 0.16f)))
            if (shine) Canvas(Modifier.fillMaxSize()) {
                val x = size.width * sweep
                drawRect(Color(0x1FFFFFFF), Offset(x, 0f), Size(60.dp.toPx(), size.height))
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content)
    }
}

@Composable
fun ProCardHeader() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f)) {
            Text("split", color = AppColors.CardInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(".", color = AppColors.Action, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        ProPill()
    }
}

/** Three equal stat cells with hairline dividers, e.g. فاتورة / جروبات / صاحب. */
@Composable
fun StatRow(cells: List<Pair<String, String>>, ink: Color = AppColors.CardInk, ink2: Color = AppColors.CardInk2, line: Color = AppColors.CardLine, big: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        cells.forEachIndexed { i, (value, label) ->
            if (i > 0) Box(Modifier.width(1.dp).height(36.dp).background(line))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, color = ink, fontWeight = FontWeight.Bold, fontSize = if (big) 24.sp else 20.sp)
                Text(label, color = ink2, fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun RowScope.BadgeTile(badge: Badge, onDark: Boolean) {
    val ink = AppColors.Text
    val ink2 = AppColors.Text2
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(20.dp)
        Box(
            Modifier.size(56.dp).clip(shape).then(
                if (badge.got) Modifier.background(AppColors.Action) else Modifier.border(1.5.dp, ink2.copy(alpha = 0.5f), shape),
            ),
            contentAlignment = Alignment.Center,
        ) { Text(if (badge.got) badge.emoji else "🔒", fontSize = 24.sp, color = if (badge.got) AppColors.OnAction else ink2) }
        Text(badge.label, color = if (badge.got) ink else ink2, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
        if (!badge.got) Text(tr("${badge.progress} من ${badge.goal}", "${badge.progress} of ${badge.goal}"), color = ink2, fontSize = 10.sp)
    }
}

/** Badges, earned first, max 4 in a row. */
@Composable
fun BadgesRow(badges: List<Badge>, onDark: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        badges.sortedByDescending { it.got }.take(4).forEach { BadgeTile(it, onDark) }
    }
}

/** Western digits → Arabic-Indic in Arabic UI. */
fun localDigits(n: Any): String = tr(n.toString().map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString(""), n.toString())


/** Screen ground tinted by the chosen card color: deep shade in dark mode, soft wash in light mode. */
@Composable
fun accentGround(accent: ProfileAccent): Color =
    if (AppColors.isDark) androidx.compose.ui.graphics.lerp(Color(accent.card), Color.Black, 0.45f)
    else androidx.compose.ui.graphics.lerp(Color(accent.glow), Color.White, 0.88f)

/** Glow blob behind the header, same hue as the card. */
@Composable
fun accentGlow(accent: ProfileAccent): Color = Color(accent.glow).copy(alpha = if (AppColors.isDark) 0.45f else 0.22f)

/** The Pro card color in effect for this screen (null = plain theme). */
val LocalProAccent = androidx.compose.runtime.staticCompositionLocalOf<ProfileAccent?> { null }

/** Buttons and cards on a Pro screen: tinted by the card color, white-ish in light, deep in dark. */
@Composable
fun proSurface(): Color = LocalProAccent.current?.let { a ->
    if (AppColors.isDark) androidx.compose.ui.graphics.lerp(Color(a.card), Color.Black, 0.15f)
    else androidx.compose.ui.graphics.lerp(Color(a.glow), Color.White, 0.93f)
} ?: AppColors.ProSurface

@Composable
fun proLine(): Color = LocalProAccent.current?.let { Color(it.glow).copy(alpha = if (AppColors.isDark) 0.35f else 0.25f) } ?: AppColors.ProLine

/** "@user · since 2026" kept left-to-right inside Arabic text. */
fun handleLine(username: String?, since: Int): String =
    listOfNotNull(username?.let { "\u2066@$it\u2069" }, "\u2066since $since\u2069").joinToString(" · ")
