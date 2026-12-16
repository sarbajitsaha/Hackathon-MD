package com.coredumped.project.features.calm

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleBarBackButton
import com.coredumped.project.common.components.TwinkleColors
import com.coredumped.project.common.utils.SoundEffects
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class DrawStroke(
    val points: MutableList<Offset>,
    val color: Color,
    val widthPx: Float
)

private enum class TraceGuide(@StringRes val labelRes: Int) {
    NONE(R.string.paint_guide_none),
    STAR(R.string.paint_guide_star),
    HEART(R.string.paint_guide_heart),
    FLOWER(R.string.paint_guide_flower),
    FISH(R.string.paint_guide_fish)
}

private val paletteColors = listOf(
    Color(0xFFE53935), // Red
    Color(0xFFFB8C00), // Orange
    Color(0xFFFDD835), // Yellow
    Color(0xFF43A047), // Green
    Color(0xFF1E88E5), // Blue
    Color(0xFF8E24AA), // Purple
    Color(0xFFF06292), // Pink
    Color(0xFF3E2723)  // Brown
)

/**
 * Zero-frustration sensory finger-paint & gentle shape tracing canvas
 * that keeps children peacefully engaged without needing any extra assets.
 */
@Composable
fun DrawingPadScreen(navController: NavController) {
    val context = LocalContext.current
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activeColor by remember { mutableStateOf(paletteColors[0]) }
    var activeStrokeWidth by remember { mutableFloatStateOf(20f) }
    var activeGuide by remember { mutableStateOf(TraceGuide.NONE) }
    var drawTick by remember { mutableLongStateOf(0L) }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TwinkleColors.ActivityCanvasBrush)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Column: Back + Color Swatches + Brush Sizes
        Column(
            modifier = Modifier
                .width(120.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TwinkleBarBackButton(onClick = { navController.popBackStack() })

            // 2-column color palette
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                paletteColors.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { color ->
                            val selected = color == activeColor
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 44.dp else 40.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 4.dp else 2.dp,
                                        color = if (selected) Color.Black else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        activeColor = color
                                        SoundEffects.playPop(context)
                                    }
                            )
                        }
                    }
                }
            }

            // Brush sizes (Small / Medium / Big)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(12f to 16.dp, 22f to 24.dp, 36f to 32.dp).forEach { (strokePx, dotDp) ->
                    val selected = activeStrokeWidth == strokePx
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color(0xFFBBDEFB) else Color.White)
                            .border(1.dp, Color(0xFF90CAF9), CircleShape)
                            .clickable { activeStrokeWidth = strokePx },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(dotDp * 0.65f)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                }
            }
        }

        // Right Column: Top guide/action bar + White Drawing Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar: Tracing guide chips + Undo & Clear
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TraceGuide.entries.forEach { guide ->
                        val selected = guide == activeGuide
                        Card(
                            modifier = Modifier.clickable { activeGuide = guide },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) Color(0xFF1E88E5) else Color.White
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (selected) Color(0xFF1565C0) else Color(0xFFBDBDBD)
                            )
                        ) {
                            Text(
                                text = stringResource(guide.labelRes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color(0xFF37474F),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                strokes.removeAt(strokes.lastIndex)
                                drawTick++
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(AppIcons.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.paint_undo), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            strokes.clear()
                            drawTick++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.paint_clear), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Drawing Canvas Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeColor, activeStrokeWidth) {
                            detectTapGestures { pos ->
                                strokes.add(DrawStroke(mutableListOf(pos, pos), activeColor, activeStrokeWidth))
                                drawTick++
                            }
                        }
                        .pointerInput(activeColor, activeStrokeWidth) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    strokes.add(DrawStroke(mutableListOf(start), activeColor, activeStrokeWidth))
                                    drawTick++
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    strokes.lastOrNull()?.points?.add(change.position)
                                    drawTick++
                                }
                            )
                        }
                ) {
                    drawTick // Observe tick for live updates
                    drawTraceGuide(activeGuide)

                    for (stroke in strokes) {
                        val pts = stroke.points
                        if (pts.size == 1 || (pts.size == 2 && pts[0] == pts[1])) {
                            drawCircle(
                                color = stroke.color,
                                radius = stroke.widthPx / 2f,
                                center = pts[0]
                            )
                        } else if (pts.size > 1) {
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x, pts[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = stroke.color,
                                style = Stroke(
                                    width = stroke.widthPx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTraceGuide(guide: TraceGuide) {
    if (guide == TraceGuide.NONE) return
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension * 0.36f
    val guideColor = Color(0xFFB0BEC5)
    val dashedStroke = Stroke(
        width = 8f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 16f))
    )

    when (guide) {
        TraceGuide.NONE -> Unit
        TraceGuide.STAR -> {
            val path = Path()
            for (i in 0..10) {
                val radius = if (i % 2 == 0) r else r * 0.45f
                val angle = (i * 36f - 90f) * (PI / 180.0)
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, guideColor, style = dashedStroke)
        }
        TraceGuide.HEART -> {
            val path = Path().apply {
                moveTo(cx, cy + r * 0.85f)
                cubicTo(cx - r * 1.3f, cy + r * 0.1f, cx - r * 0.8f, cy - r * 0.95f, cx, cy - r * 0.35f)
                cubicTo(cx + r * 0.8f, cy - r * 0.95f, cx + r * 1.3f, cy + r * 0.1f, cx, cy + r * 0.85f)
            }
            drawPath(path, guideColor, style = dashedStroke)
        }
        TraceGuide.FLOWER -> {
            val petalDist = r * 0.55f
            val petalR = r * 0.35f
            for (i in 0 until 6) {
                val a = (i * 60f) * (PI / 180.0)
                val px = cx + (petalDist * cos(a)).toFloat()
                val py = cy + (petalDist * sin(a)).toFloat()
                drawCircle(guideColor, radius = petalR, center = Offset(px, py), style = dashedStroke)
            }
            drawCircle(guideColor, radius = r * 0.28f, center = Offset(cx, cy), style = dashedStroke)
        }
        TraceGuide.FISH -> {
            val body = Path().apply {
                moveTo(cx - r * 0.8f, cy)
                cubicTo(cx - r * 0.2f, cy - r * 0.7f, cx + r * 0.5f, cy - r * 0.5f, cx + r * 0.75f, cy)
                cubicTo(cx + r * 0.5f, cy + r * 0.5f, cx - r * 0.2f, cy + r * 0.7f, cx - r * 0.8f, cy)
                moveTo(cx + r * 0.75f, cy)
                lineTo(cx + r * 1.15f, cy - r * 0.45f)
                lineTo(cx + r * 1.15f, cy + r * 0.45f)
                close()
            }
            drawPath(body, guideColor, style = dashedStroke)
            drawCircle(guideColor, radius = 12f, center = Offset(cx - r * 0.42f, cy - r * 0.12f), style = dashedStroke)
        }
    }
}
