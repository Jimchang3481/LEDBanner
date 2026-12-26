package com.zjys.marquee.ui.components

import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.DoodleBrushType
import com.zjys.marquee.model.DoodleStroke
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.NormalizedPoint
import com.zjys.marquee.model.PresetTextColors
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.ui.i18n.LocalStrings
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class DoodleTool {
    PEN,
    HIGHLIGHTER,
    ERASER,
    LASSO
}

@Composable
fun DoodleEditorDialog(
    config: MarqueeConfig,
    customFonts: List<CustomFontEntry>,
    hapticEnabled: Boolean,
    onSaveStrokes: (List<DoodleStroke>, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val density = LocalDensity.current
    val deviceAspect = rememberDeviceBannerAspectRatio()

    var activeTool by remember { mutableStateOf(DoodleTool.HIGHLIGHTER) }
    var brushColor by remember { mutableStateOf(Color(0xFFFF4081)) }
    var widthFraction by remember { mutableFloatStateOf(0.028f) }
    var showColorPicker by remember { mutableStateOf(false) }

    val strokes = remember { mutableStateListOf<DoodleStroke>().apply { addAll(config.doodleStrokes) } }
    val undoStack = remember { mutableStateListOf<List<DoodleStroke>>() }
    val redoStack = remember { mutableStateListOf<List<DoodleStroke>>() }

    var activeStrokePoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }
    var lassoPoints by remember { mutableStateOf<List<NormalizedPoint>>(emptyList()) }

    fun pushUndoSnapshot() {
        undoStack.add(strokes.toList())
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun eraseAt(normPoint: NormalizedPoint) {
        val threshold = 0.045f
        val toRemove = strokes.filter { stroke ->
            stroke.points.any { p -> hypot(p.x - normPoint.x, p.y - normPoint.y) <= threshold }
        }
        if (toRemove.isNotEmpty()) {
            strokes.removeAll(toRemove.toSet())
        }
    }

    fun deleteInsideLasso(polygon: List<NormalizedPoint>) {
        if (polygon.size < 3) return
        val toRemove = strokes.filter { stroke ->
            stroke.points.any { p -> isPointInPolygon(p, polygon) }
        }
        if (toRemove.isNotEmpty()) {
            pushUndoSnapshot()
            strokes.removeAll(toRemove.toSet())
        }
    }

    // Reusable native drawing objects
    val reusablePath = remember { AndroidPath() }
    val penPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
    }
    val highlighterGlowPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
    }
    val highlighterCorePaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
    }

    val canvasCornerPx = with(density) { 20.dp.toPx() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.doodleStudioTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(strokes.toList())
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    strokes.clear()
                                    strokes.addAll(prev)
                                }
                            },
                            enabled = undoStack.isNotEmpty()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = strings.undo)
                        }
                        IconButton(
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(strokes.toList())
                                    val next = redoStack.removeAt(redoStack.lastIndex)
                                    strokes.clear()
                                    strokes.addAll(next)
                                }
                            },
                            enabled = redoStack.isNotEmpty()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = strings.redo)
                        }
                        IconButton(
                            onClick = {
                                if (strokes.isNotEmpty()) {
                                    pushUndoSnapshot()
                                    strokes.clear()
                                }
                            },
                            enabled = strokes.isNotEmpty()
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = strings.clearAll,
                                tint = if (strokes.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                    }
                }

                // Interactive Banner Canvas matched dynamically to device screen aspect ratio
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(deviceAspect)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(20.dp)
                        )
                ) {
                    // Underlying marquee preview (static for accurate drawing around text)
                    MarqueeCanvas(
                        config = config.copy(
                            scrollMode = ScrollMode.STATIC,
                            doodleEnabled = false
                        ),
                        customFonts = customFonts,
                        fontScaleMultiplier = 0.72f,
                        animate = false,
                        cornerRadiiPx = CornerRadiiPx.uniform(canvasCornerPx),
                        modifier = Modifier.fillMaxSize()
                    )

                    // Interactive drawing layer
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeTool, brushColor, widthFraction) {
                                detectTapGestures { pos ->
                                    val nx = (pos.x / size.width).coerceIn(0f, 1f)
                                    val ny = (pos.y / size.height).coerceIn(0f, 1f)
                                    val pt = NormalizedPoint(nx, ny)
                                    when (activeTool) {
                                        DoodleTool.PEN, DoodleTool.HIGHLIGHTER -> {
                                            pushUndoSnapshot()
                                            strokes.add(
                                                DoodleStroke(
                                                    brushType = if (activeTool == DoodleTool.HIGHLIGHTER) {
                                                        DoodleBrushType.HIGHLIGHTER
                                                    } else {
                                                        DoodleBrushType.PEN
                                                    },
                                                    colorArgb = brushColor.toArgb(),
                                                    widthFraction = widthFraction,
                                                    points = listOf(pt)
                                                )
                                            )
                                        }
                                        DoodleTool.ERASER -> {
                                            val before = strokes.size
                                            val snapshot = strokes.toList()
                                            eraseAt(pt)
                                            if (strokes.size != before) {
                                                undoStack.add(snapshot)
                                                redoStack.clear()
                                            }
                                        }
                                        DoodleTool.LASSO -> Unit
                                    }
                                }
                            }
                            .pointerInput(activeTool, brushColor, widthFraction) {
                                var eraserSnapshot: List<DoodleStroke>? = null
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        val pt = NormalizedPoint(
                                            (offset.x / size.width).coerceIn(0f, 1f),
                                            (offset.y / size.height).coerceIn(0f, 1f)
                                        )
                                        when (activeTool) {
                                            DoodleTool.PEN, DoodleTool.HIGHLIGHTER -> {
                                                activeStrokePoints = listOf(pt)
                                            }
                                            DoodleTool.ERASER -> {
                                                eraserSnapshot = strokes.toList()
                                                eraseAt(pt)
                                            }
                                            DoodleTool.LASSO -> {
                                                lassoPoints = listOf(pt)
                                            }
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pt = NormalizedPoint(
                                            (change.position.x / size.width).coerceIn(0f, 1f),
                                            (change.position.y / size.height).coerceIn(0f, 1f)
                                        )
                                        when (activeTool) {
                                            DoodleTool.PEN, DoodleTool.HIGHLIGHTER -> {
                                                activeStrokePoints = activeStrokePoints + pt
                                            }
                                            DoodleTool.ERASER -> eraseAt(pt)
                                            DoodleTool.LASSO -> {
                                                lassoPoints = lassoPoints + pt
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        when (activeTool) {
                                            DoodleTool.PEN, DoodleTool.HIGHLIGHTER -> {
                                                if (activeStrokePoints.isNotEmpty()) {
                                                    pushUndoSnapshot()
                                                    strokes.add(
                                                        DoodleStroke(
                                                            brushType = if (activeTool == DoodleTool.HIGHLIGHTER) {
                                                                DoodleBrushType.HIGHLIGHTER
                                                            } else {
                                                                DoodleBrushType.PEN
                                                            },
                                                            colorArgb = brushColor.toArgb(),
                                                            widthFraction = widthFraction,
                                                            points = activeStrokePoints
                                                        )
                                                    )
                                                    activeStrokePoints = emptyList()
                                                }
                                            }
                                            DoodleTool.ERASER -> {
                                                val snap = eraserSnapshot
                                                if (snap != null && snap.size != strokes.size) {
                                                    undoStack.add(snap)
                                                    redoStack.clear()
                                                }
                                                eraserSnapshot = null
                                            }
                                            DoodleTool.LASSO -> {
                                                deleteInsideLasso(lassoPoints)
                                                lassoPoints = emptyList()
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        activeStrokePoints = emptyList()
                                        lassoPoints = emptyList()
                                        eraserSnapshot = null
                                    }
                                )
                            }
                    ) {
                        val allStrokes = if (activeStrokePoints.isNotEmpty()) {
                            strokes + DoodleStroke(
                                brushType = if (activeTool == DoodleTool.HIGHLIGHTER) {
                                    DoodleBrushType.HIGHLIGHTER
                                } else {
                                    DoodleBrushType.PEN
                                },
                                colorArgb = brushColor.toArgb(),
                                widthFraction = widthFraction,
                                points = activeStrokePoints
                            )
                        } else {
                            strokes
                        }

                        drawIntoCanvas { canvas ->
                            drawDoodleStrokesOnNativeCanvas(
                                nativeCanvas = canvas.nativeCanvas,
                                strokes = allStrokes,
                                canvasWidth = size.width,
                                canvasHeight = size.height,
                                sourceAspectRatio = deviceAspect,
                                reusablePath = reusablePath,
                                penPaint = penPaint,
                                highlighterGlowPaint = highlighterGlowPaint,
                                highlighterCorePaint = highlighterCorePaint
                            )
                        }

                        // Dashed Lasso preview polygon
                        if (lassoPoints.size >= 2) {
                            val path = Path().apply {
                                moveTo(lassoPoints[0].x * size.width, lassoPoints[0].y * size.height)
                                for (i in 1 until lassoPoints.size) {
                                    lineTo(lassoPoints[i].x * size.width, lassoPoints[i].y * size.height)
                                }
                                close()
                            }
                            drawPath(path = path, color = Color(0x33FF5252))
                            drawPath(
                                path = path,
                                color = Color(0xFFFF5252),
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                                )
                            )
                        }
                    }
                }

                // Tool selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tools = listOf(
                        Triple(DoodleTool.PEN, strings.toolPen, Icons.Rounded.Draw),
                        Triple(DoodleTool.HIGHLIGHTER, strings.toolHighlighter, Icons.Rounded.Brush),
                        Triple(DoodleTool.ERASER, strings.toolEraser, Icons.Rounded.AutoFixHigh),
                        Triple(DoodleTool.LASSO, strings.toolLasso, Icons.Rounded.Gesture)
                    )
                    tools.forEach { (tool, label, icon) ->
                        FilterChip(
                            selected = activeTool == tool,
                            onClick = { activeTool = tool },
                            label = { Text(label, maxLines = 1) },
                            leadingIcon = { Icon(icon, null, Modifier.size(16.dp)) },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Tool-specific options
                when (activeTool) {
                    DoodleTool.PEN, DoodleTool.HIGHLIGHTER -> {
                        LabeledSlider(
                            title = strings.brushSize,
                            value = widthFraction,
                            valueRange = 0.01f..0.08f,
                            valueLabel = "${(widthFraction * 1000).roundToInt()}",
                            onValueChange = { widthFraction = it }
                        )
                        ColorSwatchPicker(
                            selectedColor = brushColor,
                            presets = PresetTextColors,
                            hapticEnabled = hapticEnabled,
                            onSelectColor = { brushColor = it },
                            onOpenCustomPicker = { showColorPicker = true }
                        )
                    }
                    DoodleTool.ERASER -> {
                        Text(
                            text = strings.eraserHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DoodleTool.LASSO -> {
                        Text(
                            text = strings.lassoHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = { onSaveStrokes(strokes.toList(), deviceAspect) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.done)
                }
            }
        }
    }

    if (showColorPicker) {
        ColorPickerDialog(
            initialColor = brushColor,
            title = strings.customColorTitle,
            onColorSelected = {
                brushColor = it
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false }
        )
    }
}

/** Standard ray-casting point-in-polygon test for lasso selection. */
internal fun isPointInPolygon(point: NormalizedPoint, polygon: List<NormalizedPoint>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val xi = polygon[i].x
        val yi = polygon[i].y
        val xj = polygon[j].x
        val yj = polygon[j].y
        val intersects = ((yi > point.y) != (yj > point.y)) &&
            (point.x < (xj - xi) * (point.y - yi) / ((yj - yi).takeIf { it != 0f } ?: 1e-6f) + xi)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}
