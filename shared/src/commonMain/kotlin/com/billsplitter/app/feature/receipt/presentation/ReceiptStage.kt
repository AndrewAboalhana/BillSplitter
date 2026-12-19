/**
 * ReceiptStage — the 4:5 "story" frame around the receipt, shared by Receipt Studio (editable, captured for sharing)
 * and Memories (read-only replay of exactly what was saved).
 *
 * - Background: forest radial with soft discs (none), theme gradient (calm / bold), or the user's photo full-bleed.
 * - Without a photo the receipt auto-fits the frame. With a photo it uses [ReceiptStyle.layout]
 *   (scale, position as a fraction of the frame, rotation) — pinch / drag / rotate when [onLayoutChange] is set.
 * - [layer] (Studio only) records the frame so the shared PNG is the whole story, not just the paper.
 *
 * Created by Andrew Abo Alhana — AA
 */
package com.billsplitter.app.feature.receipt.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.billsplitter.app.core.i18n.tr
import com.billsplitter.app.core.ui.AppColors
import com.billsplitter.app.core.ui.AppIcon
import com.billsplitter.app.core.ui.AppIconView
import com.billsplitter.app.feature.receipt.domain.model.ReceiptBackground
import com.billsplitter.app.feature.receipt.domain.model.ReceiptData
import com.billsplitter.app.feature.receipt.domain.model.ReceiptStyle
import com.billsplitter.app.feature.receipt.domain.model.ReceiptTheme
import com.billsplitter.app.feature.receipt.domain.model.StageLayout

@Composable
fun ReceiptStage(
    data: ReceiptData,
    theme: ReceiptTheme,
    caption: String,
    watermark: Boolean,
    style: ReceiptStyle,
    modifier: Modifier = Modifier,
    playKey: Int = 0,
    photo: ImageBitmap? = null,
    layer: GraphicsLayer? = null,
    onLayoutChange: ((StageLayout) -> Unit)? = null,
) {
    val photoMode = style.background == ReceiptBackground.Photo && photo != null
    val accent = Color(theme.accent)
    val layout by rememberUpdatedState(style.layout)
    val onChange by rememberUpdatedState(onLayoutChange)
    var cardH by remember { mutableStateOf(0) }
    var stageSize by remember { mutableStateOf(Offset(1f, 1f)) }
    val transform = rememberTransformableState { zoom, pan, rot ->
        val l = layout
        onChange?.invoke(
            l.copy(
                scale = (l.scale * zoom).coerceIn(0.28f, 1.3f),
                x = (l.x + pan.x / stageSize.x).coerceIn(-0.6f, 0.6f),
                y = (l.y + pan.y / stageSize.y).coerceIn(-0.6f, 0.6f),
                rotation = l.rotation + rot,
            ),
        )
    }
    val density = LocalDensity.current
    // 4:5 by default; a long receipt (many people) never shrinks below 75% — the stage grows taller instead.
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val stageW = with(density) { maxWidth.toPx() }
        val cardW = with(density) { 270.dp.toPx() }
        val widthFit = minOf(stageW * 0.86f / cardW, 1.15f)
        val baseH = stageW / 0.8f
        val fitInBase = if (cardH > 0) minOf(baseH * 0.9f / cardH, widthFit) else widthFit
        val fit = if (photoMode) fitInBase else maxOf(fitInBase, minOf(0.75f, widthFit))
        val stageH = if (cardH > 0 && !photoMode) maxOf(baseH, cardH * fit / 0.9f) else baseH
        stageSize = Offset(stageW, stageH)
        Box(
            Modifier.fillMaxWidth().height(with(density) { stageH.toDp() }).clip(RoundedCornerShape(28.dp))
                .let { if (photoMode && onLayoutChange != null) it.transformable(transform) else it },
        ) {
        Box(
            Modifier.matchParentSize().let { m ->
                if (layer == null) m else m.drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                }
            },
        ) {
            when {
                photoMode -> Image(photo!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                style.background == ReceiptBackground.Soft || style.background == ReceiptBackground.Photo ->
                    Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color(theme.paper)))))
                style.background == ReceiptBackground.Bold ->
                    Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(accent, Color.Black.copy(alpha = 0.85f).compositeOver(accent)), center = Offset(stageW * 0.7f, stageH * 0.2f), radius = stageH)))
                else -> Box(Modifier.matchParentSize().background(Brush.radialGradient(listOf(AppColors.Accent, AppColors.Hero), center = Offset(stageW * 0.7f, stageH * 0.2f), radius = stageH * 0.75f))) {
                    Box(Modifier.size(160.dp).offset((-40).dp, (-30).dp).clip(CircleShape).background(Color.White.copy(alpha = 0.05f)))
                    Box(Modifier.align(Alignment.BottomEnd).size(120.dp).offset(30.dp, 30.dp).clip(CircleShape).background(AppColors.Action.copy(alpha = 0.10f)))
                }
            }
            val l = style.layout
            ReceiptCard(
                data, theme, caption, watermark = watermark, style = style, playKey = playKey,
                modifier = Modifier.align(Alignment.Center).requiredWidth(270.dp).wrapContentHeight(unbounded = true)
                    .onSizeChanged { cardH = it.height }
                    .graphicsLayer {
                        val s = if (photoMode) l.scale else fit
                        scaleX = s; scaleY = s
                        translationX = if (photoMode) l.x * stageW else 0f
                        translationY = if (photoMode) l.y * stageH else 0f
                        rotationZ = if (photoMode) l.rotation else -2f
                        shadowElevation = 28.dp.toPx(); shape = TornPaperShape(7.dp.toPx()); clip = false
                    },
            )
        }
        if (photoMode && onLayoutChange != null) {
            Row(
                Modifier.align(Alignment.TopCenter).padding(top = 10.dp).clip(RoundedCornerShape(999.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(tr("قرّب وبعّد وحرّك الفاتورة بصوابعك", "Pinch, drag and rotate the receipt"), style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 11.sp))
            }
            Box(
                Modifier.align(Alignment.BottomStart).padding(10.dp).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                    .clickable { onLayoutChange(StageLayout()) },
                contentAlignment = Alignment.Center,
            ) { AppIconView(AppIcon.Close, size = 16.dp, tint = Color.White) }
        }
    }
    }
}
