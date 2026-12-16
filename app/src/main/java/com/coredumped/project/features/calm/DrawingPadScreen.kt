package com.coredumped.project.features.calm

import android.graphics.Bitmap
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleBarBackButton
import com.coredumped.project.common.components.TwinkleColors
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import com.coredumped.project.navigation.safePopBackStack

private const val MAX_ACTIVE_FINGERS = 5
private const val MAX_UNDO_STROKES = 250
private const val POINTS_PER_HUE_STEP = 3

/**
 * Pure-Kotlin bounded stroke history with reversible Clear so an accidental
 * tap on Clear can always be recovered with one tap on Undo.
 */
internal class PaintHistory<T>(private val maxUndoStrokes: Int = MAX_UNDO_STROKES) {
    private val _strokes = ArrayList<T>()
    private var clearedSnapshot: List<T>? = null

    val strokes: List<T>
        get() = _strokes

    val canUndo: Boolean
        get() = _strokes.isNotEmpty() || clearedSnapshot != null

    val canClear: Boolean
        get() = _strokes.isNotEmpty()

    val isRestoringClearOnNextUndo: Boolean
        get() = _strokes.isEmpty() && clearedSnapshot != null

    fun addStroke(stroke: T, onEvictOldest: ((T) -> Unit)? = null) {
        clearedSnapshot = null
        if (_strokes.size >= maxUndoStrokes) {
            val evicted = _strokes.removeAt(0)
            onEvictOldest?.invoke(evicted)
        }
        _strokes.add(stroke)
    }

    fun clear(hasExternalContent: Boolean = false): Boolean {
        if (_strokes.isEmpty() && !hasExternalContent) return false
        clearedSnapshot = ArrayList(_strokes)
        _strokes.clear()
        return true
    }

    fun undo(): Boolean {
        if (_strokes.isNotEmpty()) {
            _strokes.removeAt(_strokes.lastIndex)
            return true
        }
        val snapshot = clearedSnapshot ?: return false
        _strokes.addAll(snapshot)
        clearedSnapshot = null
        return true
    }
}

internal fun shouldCommitStroke(
    pointCount: Int,
    isEraser: Boolean,
    hasCanvasContent: Boolean
): Boolean {
    if (pointCount <= 0) return false
    if (isEraser && !hasCanvasContent) return false
    return true
}

private data class PaintSwatch(
    val color: Color,
    @StringRes val labelRes: Int,
    val isRainbow: Boolean = false
)

private data class BrushPreset(
    val strokeDp: Dp,
    val eraserStrokeDp: Dp,
    val dotDp: Dp
)

private enum class TraceGuide(@StringRes val labelRes: Int) {
    NONE(R.string.paint_guide_none),
    STAR(R.string.paint_guide_star),
    FLOWER(R.string.paint_guide_flower),
    FISH(R.string.paint_guide_fish),
    SUN(R.string.paint_guide_sun),
    SMILEY(R.string.paint_guide_smiley)
}

private val paletteSwatches = listOf(
    PaintSwatch(Color(0xFFE53935), R.string.paint_color_red),
    PaintSwatch(Color(0xFFFB8C00), R.string.paint_color_orange),
    PaintSwatch(Color(0xFFFDD835), R.string.paint_color_yellow),
    PaintSwatch(Color(0xFF43A047), R.string.paint_color_green),
    PaintSwatch(Color(0xFF1E88E5), R.string.paint_color_blue),
    PaintSwatch(Color(0xFF8E24AA), R.string.paint_color_purple),
    PaintSwatch(Color(0xFFF06292), R.string.paint_color_pink),
    PaintSwatch(Color(0xFF5D4037), R.string.paint_color_brown),
    PaintSwatch(Color.Unspecified, R.string.paint_color_rainbow, isRainbow = true)
)

private val brushPresets = listOf(
    BrushPreset(strokeDp = 10.dp, eraserStrokeDp = 16.dp, dotDp = 13.dp),
    BrushPreset(strokeDp = 18.dp, eraserStrokeDp = 26.dp, dotDp = 21.dp),
    BrushPreset(strokeDp = 28.dp, eraserStrokeDp = 40.dp, dotDp = 30.dp)
)

private val RAINBOW_COLORS = arrayOf(
    Color(0xFFE53935),
    Color(0xFFFF7043),
    Color(0xFFFB8C00),
    Color(0xFFFDD835),
    Color(0xFF9CCC65),
    Color(0xFF43A047),
    Color(0xFF00ACC1),
    Color(0xFF1E88E5),
    Color(0xFF5E35B1),
    Color(0xFF8E24AA),
    Color(0xFFD81B60),
    Color(0xFFF06292)
)

private val RAINBOW_ARGB = IntArray(RAINBOW_COLORS.size) { RAINBOW_COLORS[it].toArgb() }

private val RainbowSweepBrush = Brush.sweepGradient(
    colors = listOf(
        Color(0xFFE53935),
        Color(0xFFFB8C00),
        Color(0xFFFDD835),
        Color(0xFF43A047),
        Color(0xFF00ACC1),
        Color(0xFF1E88E5),
        Color(0xFF8E24AA),
        Color(0xFFF06292),
        Color(0xFFE53935)
    )
)

private class CommittedStroke(
    val coords: FloatArray,
    val pointCount: Int,
    val colorArgb: Int,
    val isRainbow: Boolean,
    val widthPx: Float,
    val rainbowStartIdx: Int,
    val isEraser: Boolean = false
)

private class RainbowPathChunk(
    val path: Path,
    val color: Color,
    val colorIdx: Int
)

private class ActiveStroke(
    val color: Color,
    val colorArgb: Int,
    val isRainbow: Boolean,
    val widthPx: Float,
    val rainbowStartIdx: Int,
    val isEraser: Boolean = false
) {
    var coords = FloatArray(64)
        private set
    var pointCount = 0
        private set

    val strokeStyle = Stroke(
        width = widthPx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round
    )
    val livePath: Path = Path()
    val rainbowChunks: ArrayList<RainbowPathChunk> = ArrayList(8)

    private var prevMidX = 0f
    private var prevMidY = 0f

    fun addPoint(x: Float, y: Float, minDistSq: Float): Boolean {
        if (pointCount == 0) {
            coords[0] = x
            coords[1] = y
            pointCount = 1
            return true
        }
        val lastIdx = (pointCount - 1) * 2
        val dx = x - coords[lastIdx]
        val dy = y - coords[lastIdx + 1]
        if (dx * dx + dy * dy < minDistSq) {
            return false
        }

        val required = (pointCount + 1) * 2
        if (required > coords.size) {
            coords = coords.copyOf(coords.size * 2)
        }
        val stepIdx = pointCount
        coords[stepIdx * 2] = x
        coords[stepIdx * 2 + 1] = y
        pointCount++

        if (stepIdx == 1) {
            val x0 = coords[0]
            val y0 = coords[1]
            val midX = (x0 + x) * 0.5f
            val midY = (y0 + y) * 0.5f
            if (!isRainbow) {
                livePath.moveTo(x0, y0)
                livePath.lineTo(midX, midY)
            } else {
                val colorIdx = rainbowStartIdx % RAINBOW_COLORS.size
                val chunkPath = Path().apply {
                    moveTo(x0, y0)
                    lineTo(midX, midY)
                }
                rainbowChunks.add(RainbowPathChunk(chunkPath, RAINBOW_COLORS[colorIdx], colorIdx))
            }
            prevMidX = midX
            prevMidY = midY
        } else {
            val prevX = coords[(stepIdx - 1) * 2]
            val prevY = coords[(stepIdx - 1) * 2 + 1]
            val midX = (prevX + x) * 0.5f
            val midY = (prevY + y) * 0.5f
            if (!isRainbow) {
                livePath.quadraticTo(prevX, prevY, midX, midY)
            } else {
                val colorIdx = (rainbowStartIdx + (stepIdx - 1) / POINTS_PER_HUE_STEP) % RAINBOW_COLORS.size
                val lastChunk = rainbowChunks.lastOrNull()
                if (lastChunk != null && lastChunk.colorIdx == colorIdx) {
                    lastChunk.path.quadraticTo(prevX, prevY, midX, midY)
                } else {
                    val chunkPath = Path().apply {
                        moveTo(prevMidX, prevMidY)
                        quadraticTo(prevX, prevY, midX, midY)
                    }
                    rainbowChunks.add(RainbowPathChunk(chunkPath, RAINBOW_COLORS[colorIdx], colorIdx))
                }
            }
            prevMidX = midX
            prevMidY = midY
        }
        return true
    }

    fun toCommittedStroke(): CommittedStroke {
        return CommittedStroke(
            coords = coords.copyOf(pointCount * 2),
            pointCount = pointCount,
            colorArgb = colorArgb,
            isRainbow = isRainbow,
            widthPx = widthPx,
            rainbowStartIdx = rainbowStartIdx,
            isEraser = isEraser
        )
    }
}

/**
 * Fixed 5-slot active finger tracker avoiding Long boxing and Iterator allocations
 * on low-end Android phones.
 */
private class ActivePointerTracker(maxPointers: Int = MAX_ACTIVE_FINGERS) {
    val pointerIds = LongArray(maxPointers) { -1L }
    val strokes = arrayOfNulls<ActiveStroke>(maxPointers)

    fun findIndex(id: Long): Int {
        for (i in pointerIds.indices) {
            if (pointerIds[i] == id) return i
        }
        return -1
    }

    fun start(id: Long, stroke: ActiveStroke): Boolean {
        val existing = findIndex(id)
        if (existing >= 0) {
            strokes[existing] = stroke
            return true
        }
        for (i in pointerIds.indices) {
            if (pointerIds[i] == -1L) {
                pointerIds[i] = id
                strokes[i] = stroke
                return true
            }
        }
        return false
    }

    fun get(id: Long): ActiveStroke? {
        val idx = findIndex(id)
        return if (idx >= 0) strokes[idx] else null
    }

    fun remove(id: Long): ActiveStroke? {
        val idx = findIndex(id)
        if (idx < 0) return null
        val removed = strokes[idx]
        pointerIds[idx] = -1L
        strokes[idx] = null
        return removed
    }

    inline fun drainAll(action: (ActiveStroke) -> Unit) {
        for (i in pointerIds.indices) {
            val s = strokes[i]
            if (s != null) {
                pointerIds[i] = -1L
                strokes[i] = null
                action(s)
            }
        }
    }

    fun clearAll() {
        for (i in pointerIds.indices) {
            pointerIds[i] = -1L
            strokes[i] = null
        }
    }
}

/**
 * Offscreen ARGB_8888 bitmap cache so completed strokes render in O(1)
 * (1 textured drawBitmap call per frame) regardless of total stroke count.
 */
private class CanvasBitmapEngine {
    private var mainBitmap: Bitmap? = null
    private var mainCanvas: android.graphics.Canvas? = null

    private var overflowBitmap: Bitmap? = null
    private var overflowCanvas: android.graphics.Canvas? = null
    private var clearedOverflowBitmap: Bitmap? = null

    private val scratchPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    private val scratchPath = android.graphics.Path()
    private val clearXfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)

    val hasOverflowContent: Boolean
        get() = overflowBitmap != null

    fun ensureSize(w: Int, h: Int, historyStrokes: List<CommittedStroke>) {
        if (w <= 0 || h <= 0) return
        val current = mainBitmap
        if (current != null && current.width == w && current.height == h) return

        val nextMain = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val nextCanvas = android.graphics.Canvas(nextMain)
        mainBitmap = nextMain
        mainCanvas = nextCanvas

        val oldOverflow = overflowBitmap
        if (oldOverflow != null && (oldOverflow.width != w || oldOverflow.height != h)) {
            val resizedOverflow = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val resizedCanvas = android.graphics.Canvas(resizedOverflow)
            resizedCanvas.drawBitmap(oldOverflow, 0f, 0f, null)
            overflowBitmap = resizedOverflow
            overflowCanvas = resizedCanvas
        }
        clearedOverflowBitmap = null

        rebuildMainCanvas(historyStrokes)
    }

    fun bakeStrokeToMain(stroke: CommittedStroke) {
        clearedOverflowBitmap = null
        val canvas = mainCanvas ?: return
        drawCommittedStroke(canvas, stroke)
    }

    fun bakeEvictedToOverflow(stroke: CommittedStroke) {
        val main = mainBitmap ?: return
        var canvas = overflowCanvas
        if (canvas == null) {
            val bmp = Bitmap.createBitmap(main.width, main.height, Bitmap.Config.ARGB_8888)
            canvas = android.graphics.Canvas(bmp)
            overflowBitmap = bmp
            overflowCanvas = canvas
        }
        drawCommittedStroke(canvas, stroke)
    }

    fun onClear() {
        clearedOverflowBitmap = overflowBitmap
        overflowBitmap = null
        overflowCanvas = null
        mainCanvas?.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
    }

    fun onUndo(restoredFromClear: Boolean, historyStrokes: List<CommittedStroke>) {
        if (restoredFromClear && clearedOverflowBitmap != null) {
            overflowBitmap = clearedOverflowBitmap
            overflowCanvas = android.graphics.Canvas(overflowBitmap!!)
            clearedOverflowBitmap = null
        }
        rebuildMainCanvas(historyStrokes)
    }

    fun drawInto(drawScope: DrawScope) {
        val bmp = mainBitmap ?: return
        drawScope.drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawBitmap(bmp, 0f, 0f, null)
        }
    }

    private fun rebuildMainCanvas(historyStrokes: List<CommittedStroke>) {
        val canvas = mainCanvas ?: return
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        overflowBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }
        for (i in 0 until historyStrokes.size) {
            drawCommittedStroke(canvas, historyStrokes[i])
        }
    }

    private fun drawCommittedStroke(canvas: android.graphics.Canvas, stroke: CommittedStroke) {
        val count = stroke.pointCount
        if (count <= 0) return

        scratchPaint.xfermode = if (stroke.isEraser) clearXfermode else null
        try {
            val coords = stroke.coords
            if (count == 1) {
                scratchPaint.style = android.graphics.Paint.Style.FILL
                scratchPaint.color = when {
                    stroke.isEraser -> android.graphics.Color.BLACK
                    stroke.isRainbow -> RAINBOW_ARGB[stroke.rainbowStartIdx % RAINBOW_ARGB.size]
                    else -> stroke.colorArgb
                }
                canvas.drawCircle(coords[0], coords[1], stroke.widthPx * 0.5f, scratchPaint)
                return
            }

            scratchPaint.style = android.graphics.Paint.Style.STROKE
            scratchPaint.strokeWidth = stroke.widthPx

            if (stroke.isEraser || !stroke.isRainbow) {
                scratchPaint.color = if (stroke.isEraser) android.graphics.Color.BLACK else stroke.colorArgb
                scratchPath.reset()
                val x0 = coords[0]
                val y0 = coords[1]
                val x1 = coords[2]
                val y1 = coords[3]
                scratchPath.moveTo(x0, y0)
                scratchPath.lineTo((x0 + x1) * 0.5f, (y0 + y1) * 0.5f)
                for (i in 2 until count) {
                    val px = coords[(i - 1) * 2]
                    val py = coords[(i - 1) * 2 + 1]
                    val cx = coords[i * 2]
                    val cy = coords[i * 2 + 1]
                    scratchPath.quadTo(px, py, (px + cx) * 0.5f, (py + cy) * 0.5f)
                }
                val lastIdx = (count - 1) * 2
                scratchPath.lineTo(coords[lastIdx], coords[lastIdx + 1])
                canvas.drawPath(scratchPath, scratchPaint)
            } else {
                var currentColorIdx = stroke.rainbowStartIdx % RAINBOW_ARGB.size
                scratchPath.reset()
                val x0 = coords[0]
                val y0 = coords[1]
                val x1 = coords[2]
                val y1 = coords[3]
                var prevMidX = (x0 + x1) * 0.5f
                var prevMidY = (y0 + y1) * 0.5f
                scratchPath.moveTo(x0, y0)
                scratchPath.lineTo(prevMidX, prevMidY)

                for (i in 2 until count) {
                    val colorIdx = (stroke.rainbowStartIdx + (i - 1) / POINTS_PER_HUE_STEP) % RAINBOW_ARGB.size
                    val px = coords[(i - 1) * 2]
                    val py = coords[(i - 1) * 2 + 1]
                    val cx = coords[i * 2]
                    val cy = coords[i * 2 + 1]
                    val midX = (px + cx) * 0.5f
                    val midY = (py + cy) * 0.5f
                    if (colorIdx != currentColorIdx) {
                        scratchPaint.color = RAINBOW_ARGB[currentColorIdx]
                        canvas.drawPath(scratchPath, scratchPaint)
                        scratchPath.reset()
                        scratchPath.moveTo(prevMidX, prevMidY)
                        currentColorIdx = colorIdx
                    }
                    scratchPath.quadTo(px, py, midX, midY)
                    prevMidX = midX
                    prevMidY = midY
                }
                val lastIdx = (count - 1) * 2
                scratchPath.lineTo(coords[lastIdx], coords[lastIdx + 1])
                scratchPaint.color = RAINBOW_ARGB[currentColorIdx]
                canvas.drawPath(scratchPath, scratchPaint)
            }
        } finally {
            scratchPaint.xfermode = null
        }
    }
}

private class GuidePathCache {
    private var lastGuide: TraceGuide = TraceGuide.NONE
    private var lastW = 0f
    private var lastH = 0f
    private var cachedPath: Path? = null

    fun getPath(guide: TraceGuide, width: Float, height: Float): Path? {
        if (guide == TraceGuide.NONE || width <= 0f || height <= 0f) return null
        if (guide == lastGuide && width == lastW && height == lastH && cachedPath != null) {
            return cachedPath
        }
        val built = buildTraceGuidePath(guide, width, height)
        lastGuide = guide
        lastW = width
        lastH = height
        cachedPath = built
        return built
    }
}

/**
 * Zero-frustration sensory finger-paint & gentle shape tracing canvas tailored for
 * 5-9 year old learners with intellectual disabilities on compact, low-end Android phones.
 */
@Composable
fun DrawingPadScreen(navController: NavController) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val history = remember { PaintHistory<CommittedStroke>(MAX_UNDO_STROKES) }
    val bitmapEngine = remember { CanvasBitmapEngine() }
    val activePointers = remember { ActivePointerTracker(MAX_ACTIVE_FINGERS) }
    val guidePathCache = remember { GuidePathCache() }

    var activeSwatch by remember { mutableStateOf(paletteSwatches[0]) }
    var isEraserSelected by remember { mutableStateOf(false) }
    var selectedBrushIndex by remember { mutableIntStateOf(1) } // Medium (18.dp) highlighted by default
    var activeGuide by remember { mutableStateOf(TraceGuide.NONE) }
    var drawTick by remember { mutableLongStateOf(0L) }
    var canUndo by remember { mutableStateOf(false) }
    var canClear by remember { mutableStateOf(false) }

    val rainbowSeedRef = remember { intArrayOf(0) }
    val offscreenLayerPaint = remember { Paint() }

    val activeStrokeWidthPx = with(density) {
        val preset = brushPresets[selectedBrushIndex]
        (if (isEraserSelected) preset.eraserStrokeDp else preset.strokeDp).toPx()
    }
    val minPointDistSq = remember(density) {
        val d = with(density) { 3.dp.toPx() }
        d * d
    }
    val guideDashedStroke = remember(density) {
        with(density) {
            Stroke(
                width = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx()))
            )
        }
    }
    val eraserCursorRingStroke = remember(density) {
        Stroke(width = with(density) { 2.dp.toPx() })
    }

    val currentSwatch by rememberUpdatedState(activeSwatch)
    val currentIsEraser by rememberUpdatedState(isEraserSelected)
    val currentBrushPx by rememberUpdatedState(activeStrokeWidthPx)

    fun hasCanvasContent(): Boolean = history.canClear || bitmapEngine.hasOverflowContent

    fun syncActionStates() {
        canUndo = history.canUndo
        canClear = hasCanvasContent()
    }

    fun commitFinishedStroke(stroke: ActiveStroke) {
        if (!shouldCommitStroke(stroke.pointCount, stroke.isEraser, hasCanvasContent())) return
        val committed = stroke.toCommittedStroke()
        history.addStroke(committed) { evicted ->
            bitmapEngine.bakeEvictedToOverflow(evicted)
        }
        bitmapEngine.bakeStrokeToMain(committed)
        syncActionStates()
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(TwinkleColors.ActivityCanvasBrush)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left Column (144.dp): Back + 3x3 Color/Rainbow Swatches + Rubber + 3 Chunky Brush Sizes
        Column(
            modifier = Modifier
                .width(144.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                TwinkleBarBackButton(onClick = { navController.safePopBackStack() })
            }

            // Symmetric 3x3 palette (8 solid colors + Rainbow wheel) with fixed 44.dp slots
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (rowIdx in 0 until 3) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (colIdx in 0 until 3) {
                            val swatch = paletteSwatches[rowIdx * 3 + colIdx]
                            val selected = !isEraserSelected && swatch == activeSwatch
                            val label = stringResource(swatch.labelRes)
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = label }
                                    .clickable(role = Role.Button) {
                                        isEraserSelected = false
                                        activeSwatch = swatch
                                        SoundEffects.playPop(context)
                                        SpeechHelper.speakRes(context, swatch.labelRes)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                val visualSize = if (selected) 44.dp else 38.dp
                                val baseModifier = Modifier
                                    .size(visualSize)
                                    .clip(CircleShape)
                                    .then(
                                        if (swatch.isRainbow) {
                                            Modifier.background(RainbowSweepBrush)
                                        } else {
                                            Modifier.background(swatch.color)
                                        }
                                    )
                                    .border(
                                        width = if (selected) 3.5.dp else 2.dp,
                                        color = if (selected) Color(0xFF0F172A) else Color.White,
                                        shape = CircleShape
                                    )
                                Box(
                                    modifier = baseModifier,
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .border(2.dp, Color.White, CircleShape)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Chunky visual Rubber (Eraser) tool card aligned with the 3x3 color grid
            val eraserLabel = stringResource(R.string.paint_eraser)
            Card(
                modifier = Modifier
                    .size(width = 144.dp, height = 42.dp)
                    .semantics { contentDescription = eraserLabel }
                    .clickable(role = Role.Button) {
                        isEraserSelected = true
                        SoundEffects.playPop(context)
                        SpeechHelper.speak(
                            context,
                            eraserLabel,
                            voiceKey = "flashcards_eraser"
                        )
                    },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isEraserSelected) Color(0xFF1E88E5) else Color.White
                ),
                border = BorderStroke(
                    width = if (isEraserSelected) 2.5.dp else 1.5.dp,
                    color = if (isEraserSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1)
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = if (isEraserSelected) 3.dp else 1.dp
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    RubberIconCanvas(
                        selected = isEraserSelected,
                        modifier = Modifier.size(width = 58.dp, height = 28.dp)
                    )
                }
            }

            // 3 chunky finger-friendly brush/rubber sizes (44.dp touch targets aligned under 3x3 grid)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                brushPresets.forEachIndexed { idx, preset ->
                    val selected = idx == selectedBrushIndex
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color(0xFFDCEEFB) else Color.White)
                            .border(
                                width = if (selected) 2.5.dp else 1.5.dp,
                                color = if (selected) Color(0xFF1E88E5) else Color(0xFFB0BEC5),
                                shape = CircleShape
                            )
                            .clickable(role = Role.Button) {
                                selectedBrushIndex = idx
                                SoundEffects.playTap(context)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val dotMod = Modifier
                            .size(preset.dotDp)
                            .clip(CircleShape)
                            .then(
                                when {
                                    isEraserSelected -> Modifier
                                        .background(Color(0xFFF8BBD0))
                                        .border(2.dp, Color(0xFFC2185B), CircleShape)
                                    activeSwatch.isRainbow -> Modifier.background(RainbowSweepBrush)
                                    else -> Modifier.background(activeSwatch.color)
                                }
                            )
                        Box(modifier = dotMod)
                    }
                }
            }
        }

        // Right Area: Picture Guide Bar + Undo/Clear + Multi-Touch White Canvas
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Visual picture guide buttons (fit flat on 640dp+, scroll safely on ultra-narrow phones)
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TraceGuide.entries.forEach { guide ->
                        val selected = guide == activeGuide
                        val guideLabel = stringResource(guide.labelRes)
                        Card(
                            modifier = Modifier
                                .size(width = 48.dp, height = 46.dp)
                                .semantics { contentDescription = guideLabel }
                                .clickable(role = Role.Button) {
                                    activeGuide = guide
                                    SoundEffects.playTap(context)
                                    SpeechHelper.speakRes(context, guide.labelRes)
                                },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) Color(0xFF1E88E5) else Color.White
                            ),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.5.dp,
                                color = if (selected) Color(0xFF0D47A1) else Color(0xFFCBD5E1)
                            ),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = if (selected) 3.dp else 1.dp
                            )
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                GuideIconCanvas(
                                    guide = guide,
                                    tint = if (selected) Color.White else Color(0xFF334155),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Large icon-only Undo (recovers Clear!) & Clear buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val undoLabel = stringResource(R.string.paint_undo)
                    Card(
                        modifier = Modifier
                            .size(width = 52.dp, height = 46.dp)
                            .alpha(if (canUndo) 1f else 0.42f)
                            .clickable(enabled = canUndo, role = Role.Button) {
                                val restoringClear = history.isRestoringClearOnNextUndo
                                if (history.undo()) {
                                    bitmapEngine.onUndo(restoringClear, history.strokes)
                                    if (restoringClear) {
                                        SoundEffects.playPop(context)
                                    } else {
                                        SoundEffects.playTap(context)
                                    }
                                    syncActionStates()
                                    drawTick++
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFF9800)),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (canUndo) 3.dp else 0.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Undo,
                                contentDescription = undoLabel,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    val clearLabel = stringResource(R.string.paint_clear)
                    Card(
                        modifier = Modifier
                            .size(width = 52.dp, height = 46.dp)
                            .alpha(if (canClear) 1f else 0.42f)
                            .clickable(enabled = canClear, role = Role.Button) {
                                activePointers.clearAll()
                                if (history.clear(hasExternalContent = bitmapEngine.hasOverflowContent)) {
                                    bitmapEngine.onClear()
                                    SoundEffects.playTap(context)
                                    syncActionStates()
                                    drawTick++
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE53935)),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (canClear) 3.dp else 0.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = clearLabel,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            // Drawing Canvas Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                firstDown.consume()

                                fun startStrokeForPointer(pid: Long, pos: Offset) {
                                    val erasing = currentIsEraser
                                    val swatch = currentSwatch
                                    val isRainbow = !erasing && swatch.isRainbow
                                    val seed = if (isRainbow) {
                                        val s = rainbowSeedRef[0]
                                        rainbowSeedRef[0] = (s + 2) % RAINBOW_COLORS.size
                                        s
                                    } else {
                                        0
                                    }
                                    val solidColor = when {
                                        erasing -> Color.White
                                        isRainbow -> RAINBOW_COLORS[seed]
                                        else -> swatch.color
                                    }
                                    val stroke = ActiveStroke(
                                        color = solidColor,
                                        colorArgb = if (erasing || isRainbow) 0 else solidColor.toArgb(),
                                        isRainbow = isRainbow,
                                        widthPx = currentBrushPx,
                                        rainbowStartIdx = seed,
                                        isEraser = erasing
                                    )
                                    stroke.addPoint(pos.x, pos.y, minPointDistSq)
                                    if (activePointers.start(pid, stroke)) {
                                        drawTick++
                                    }
                                }

                                startStrokeForPointer(firstDown.id.value, firstDown.position)

                                do {
                                    val event = awaitPointerEvent()
                                    var anyPressed = false
                                    val changes = event.changes
                                    for (i in 0 until changes.size) {
                                        val change = changes[i]
                                        val pid = change.id.value
                                        if (change.pressed) {
                                            anyPressed = true
                                            if (!change.previousPressed) {
                                                startStrokeForPointer(pid, change.position)
                                            } else {
                                                val stroke = activePointers.get(pid)
                                                if (stroke != null && stroke.addPoint(
                                                        change.position.x,
                                                        change.position.y,
                                                        minPointDistSq
                                                    )
                                                ) {
                                                    drawTick++
                                                }
                                            }
                                            change.consume()
                                        } else if (change.previousPressed) {
                                            val finished = activePointers.remove(pid)
                                            if (finished != null) {
                                                commitFinishedStroke(finished)
                                                drawTick++
                                            }
                                            change.consume()
                                        }
                                    }
                                } while (anyPressed)

                                var drainedAny = false
                                activePointers.drainAll { remaining ->
                                    commitFinishedStroke(remaining)
                                    drainedAny = true
                                }
                                if (drainedAny) {
                                    drawTick++
                                }
                            }
                        }
                ) {
                    // Observe tick to trigger redraw on pointer/history updates
                    drawTick

                    val wInt = size.width.toInt()
                    val hInt = size.height.toInt()
                    bitmapEngine.ensureSize(wInt, hInt, history.strokes)

                    // 1. Pre-cached dashed tracing guide (0 allocations per frame)
                    val guidePath = guidePathCache.getPath(activeGuide, size.width, size.height)
                    if (guidePath != null) {
                        drawPath(
                            path = guidePath,
                            color = Color(0xFFB0BEC5),
                            style = guideDashedStroke
                        )
                    }

                    // 2. Completed strokes + currently pressed live finger strokes (1..5)
                    val liveStrokes = activePointers.strokes
                    var hasLiveEraser = false
                    for (i in liveStrokes.indices) {
                        if (liveStrokes[i]?.isEraser == true) {
                            hasLiveEraser = true
                            break
                        }
                    }

                    fun DrawScope.drawLiveStrokes() {
                        for (i in liveStrokes.indices) {
                            val active = liveStrokes[i] ?: continue
                            val count = active.pointCount
                            if (active.isEraser) {
                                if (count == 1) {
                                    drawCircle(
                                        color = Color.Black,
                                        radius = active.widthPx * 0.5f,
                                        center = Offset(active.coords[0], active.coords[1]),
                                        blendMode = BlendMode.Clear
                                    )
                                } else if (count > 1) {
                                    drawPath(
                                        path = active.livePath,
                                        color = Color.Black,
                                        style = active.strokeStyle,
                                        blendMode = BlendMode.Clear
                                    )
                                    val tipIdx = (count - 1) * 2
                                    drawCircle(
                                        color = Color.Black,
                                        radius = active.widthPx * 0.5f,
                                        center = Offset(active.coords[tipIdx], active.coords[tipIdx + 1]),
                                        blendMode = BlendMode.Clear
                                    )
                                }
                            } else if (count == 1) {
                                drawCircle(
                                    color = active.color,
                                    radius = active.widthPx * 0.5f,
                                    center = Offset(active.coords[0], active.coords[1])
                                )
                            } else if (count > 1) {
                                if (!active.isRainbow) {
                                    drawPath(
                                        path = active.livePath,
                                        color = active.color,
                                        style = active.strokeStyle
                                    )
                                } else {
                                    val chunks = active.rainbowChunks
                                    for (c in 0 until chunks.size) {
                                        val chunk = chunks[c]
                                        drawPath(
                                            path = chunk.path,
                                            color = chunk.color,
                                            style = active.strokeStyle
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (hasLiveEraser) {
                        drawContext.canvas.saveLayer(
                            Rect(0f, 0f, size.width, size.height),
                            offscreenLayerPaint
                        )
                        try {
                            bitmapEngine.drawInto(this)
                            drawLiveStrokes()
                        } finally {
                            drawContext.canvas.restore()
                        }
                        // Gentle fingertip outline ring so the child sees the rubber size and position
                        for (i in liveStrokes.indices) {
                            val active = liveStrokes[i] ?: continue
                            if (active.isEraser && active.pointCount > 0) {
                                val tipIdx = (active.pointCount - 1) * 2
                                drawCircle(
                                    color = Color(0xFFE91E63).copy(alpha = 0.55f),
                                    radius = active.widthPx * 0.5f,
                                    center = Offset(active.coords[tipIdx], active.coords[tipIdx + 1]),
                                    style = eraserCursorRingStroke
                                )
                            }
                        }
                    } else {
                        bitmapEngine.drawInto(this)
                        drawLiveStrokes()
                    }
                }
            }
        }
    }
}

@Composable
private fun RubberIconCanvas(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.46f
        val cy = h * 0.50f
        val bodyW = w * 0.62f
        val bodyH = h * 0.62f
        val left = cx - bodyW * 0.5f
        val top = cy - bodyH * 0.5f
        val splitX = left + bodyW * 0.44f
        val corner = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        val strokeWidth = 2.dp.toPx()
        val outlineColor = if (selected) Color.White else Color(0xFF334155)
        val trailColor = if (selected) Color.White else Color(0xFF94A3B8)

        withTransform({
            rotate(degrees = -18f, pivot = Offset(cx, cy))
        }) {
            // Left exposed pink rubber half
            clipRect(left = left, top = top, right = splitX, bottom = top + bodyH) {
                drawRoundRect(
                    color = Color(0xFFF48FB1),
                    topLeft = Offset(left, top),
                    size = Size(bodyW, bodyH),
                    cornerRadius = corner
                )
            }
            // Right teal sleeve half
            clipRect(left = splitX, top = top, right = left + bodyW, bottom = top + bodyH) {
                drawRoundRect(
                    color = Color(0xFF26A69A),
                    topLeft = Offset(left, top),
                    size = Size(bodyW, bodyH),
                    cornerRadius = corner
                )
            }
            // Divider line between rubber tip and sleeve
            drawLine(
                color = outlineColor,
                start = Offset(splitX, top),
                end = Offset(splitX, top + bodyH),
                strokeWidth = strokeWidth
            )
            // Outer border of the school rubber
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(left, top),
                size = Size(bodyW, bodyH),
                cornerRadius = corner,
                style = Stroke(width = strokeWidth)
            )
        }

        // Gentle rub-trail line and crumb dot at bottom-right
        drawLine(
            color = trailColor,
            start = Offset(w * 0.66f, h * 0.84f),
            end = Offset(w * 0.90f, h * 0.84f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = trailColor,
            radius = 1.6.dp.toPx(),
            center = Offset(w * 0.96f, h * 0.84f)
        )
    }
}

@Composable
private fun GuideIconCanvas(
    guide: TraceGuide,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = min(w, h) * 0.42f
        val stroke = Stroke(
            width = 2.4.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (guide) {
            TraceGuide.NONE -> {
                val wave = Path().apply {
                    moveTo(w * 0.14f, h * 0.68f)
                    cubicTo(
                        w * 0.36f, h * 0.08f,
                        w * 0.62f, h * 0.90f,
                        w * 0.84f, h * 0.30f
                    )
                }
                drawPath(wave, color = tint, style = stroke)
                drawCircle(color = tint, radius = 2.4.dp.toPx(), center = Offset(w * 0.84f, h * 0.30f))
            }
            TraceGuide.STAR -> {
                val path = Path()
                for (i in 0..9) {
                    val radius = if (i % 2 == 0) r else r * 0.45f
                    val angle = (i * 36f - 90f) * (PI / 180.0)
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                drawPath(path, color = tint, style = stroke)
            }
            TraceGuide.FLOWER -> {
                val petalDist = r * 0.54f
                val petalR = r * 0.33f
                for (i in 0 until 6) {
                    val a = (i * 60f) * (PI / 180.0)
                    val px = cx + (petalDist * cos(a)).toFloat()
                    val py = cy + (petalDist * sin(a)).toFloat()
                    drawCircle(color = tint, radius = petalR, center = Offset(px, py), style = stroke)
                }
                drawCircle(color = tint, radius = r * 0.24f, center = Offset(cx, cy), style = stroke)
            }
            TraceGuide.FISH -> {
                val fx = cx - r * 0.14f
                val body = Path().apply {
                    moveTo(fx - r * 0.82f, cy)
                    cubicTo(fx - r * 0.22f, cy - r * 0.72f, fx + r * 0.48f, cy - r * 0.52f, fx + r * 0.72f, cy)
                    cubicTo(fx + r * 0.48f, cy + r * 0.52f, fx - r * 0.22f, cy + r * 0.72f, fx - r * 0.82f, cy)
                    moveTo(fx + r * 0.72f, cy)
                    lineTo(fx + r * 1.12f, cy - r * 0.46f)
                    lineTo(fx + r * 1.12f, cy + r * 0.46f)
                    close()
                }
                drawPath(body, color = tint, style = stroke)
                drawCircle(
                    color = tint,
                    radius = 1.8.dp.toPx(),
                    center = Offset(fx - r * 0.38f, cy - r * 0.10f)
                )
            }
            TraceGuide.SUN -> {
                drawCircle(color = tint, radius = r * 0.42f, center = Offset(cx, cy), style = stroke)
                val inner = r * 0.64f
                val outer = r * 0.96f
                for (i in 0 until 8) {
                    val a = (i * 45f) * (PI / 180.0)
                    val ca = cos(a).toFloat()
                    val sa = sin(a).toFloat()
                    drawLine(
                        color = tint,
                        start = Offset(cx + inner * ca, cy + inner * sa),
                        end = Offset(cx + outer * ca, cy + outer * sa),
                        strokeWidth = stroke.width,
                        cap = StrokeCap.Round
                    )
                }
            }
            TraceGuide.SMILEY -> {
                drawCircle(color = tint, radius = r * 0.88f, center = Offset(cx, cy), style = stroke)
                val eyeR = 1.9.dp.toPx()
                drawCircle(color = tint, radius = eyeR, center = Offset(cx - r * 0.30f, cy - r * 0.20f))
                drawCircle(color = tint, radius = eyeR, center = Offset(cx + r * 0.30f, cy - r * 0.20f))
                val smile = Path().apply {
                    moveTo(cx - r * 0.42f, cy + r * 0.14f)
                    quadraticTo(cx, cy + r * 0.62f, cx + r * 0.42f, cy + r * 0.14f)
                }
                drawPath(smile, color = tint, style = stroke)
            }
        }
    }
}

private fun buildTraceGuidePath(guide: TraceGuide, width: Float, height: Float): Path {
    val cx = width * 0.5f
    val cy = height * 0.5f
    val r = min(width, height) * 0.37f
    val path = Path()

    when (guide) {
        TraceGuide.NONE -> Unit
        TraceGuide.STAR -> {
            for (i in 0..9) {
                val radius = if (i % 2 == 0) r else r * 0.45f
                val angle = (i * 36f - 90f) * (PI / 180.0)
                val x = cx + (radius * cos(angle)).toFloat()
                val y = cy + (radius * sin(angle)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
        }
        TraceGuide.FLOWER -> {
            val petalDist = r * 0.55f
            val petalR = r * 0.35f
            for (i in 0 until 6) {
                val a = (i * 60f) * (PI / 180.0)
                val px = cx + (petalDist * cos(a)).toFloat()
                val py = cy + (petalDist * sin(a)).toFloat()
                path.addOval(Rect(center = Offset(px, py), radius = petalR))
            }
            path.addOval(Rect(center = Offset(cx, cy), radius = r * 0.28f))
        }
        TraceGuide.FISH -> {
            val fx = cx - r * 0.12f
            path.moveTo(fx - r * 0.8f, cy)
            path.cubicTo(
                fx - r * 0.2f, cy - r * 0.7f,
                fx + r * 0.5f, cy - r * 0.5f,
                fx + r * 0.75f, cy
            )
            path.cubicTo(
                fx + r * 0.5f, cy + r * 0.5f,
                fx - r * 0.2f, cy + r * 0.7f,
                fx - r * 0.8f, cy
            )
            path.moveTo(fx + r * 0.75f, cy)
            path.lineTo(fx + r * 1.15f, cy - r * 0.45f)
            path.lineTo(fx + r * 1.15f, cy + r * 0.45f)
            path.close()
            path.addOval(Rect(center = Offset(fx - r * 0.42f, cy - r * 0.12f), radius = r * 0.10f))
        }
        TraceGuide.SUN -> {
            path.addOval(Rect(center = Offset(cx, cy), radius = r * 0.45f))
            val inner = r * 0.62f
            val outer = r * 0.96f
            for (i in 0 until 8) {
                val a = (i * 45f) * (PI / 180.0)
                val ca = cos(a).toFloat()
                val sa = sin(a).toFloat()
                path.moveTo(cx + inner * ca, cy + inner * sa)
                path.lineTo(cx + outer * ca, cy + outer * sa)
            }
        }
        TraceGuide.SMILEY -> {
            path.addOval(Rect(center = Offset(cx, cy), radius = r * 0.88f))
            val eyeR = r * 0.11f
            path.addOval(Rect(center = Offset(cx - r * 0.30f, cy - r * 0.20f), radius = eyeR))
            path.addOval(Rect(center = Offset(cx + r * 0.30f, cy - r * 0.20f), radius = eyeR))
            path.moveTo(cx - r * 0.44f, cy + r * 0.14f)
            path.quadraticTo(cx, cy + r * 0.64f, cx + r * 0.44f, cy + r * 0.14f)
        }
    }

    return path
}
