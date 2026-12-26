package com.zjys.marquee.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.SweepGradient
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.DoodleBrushType
import com.zjys.marquee.model.DoodleStroke
import com.zjys.marquee.model.DotMatrixStyle
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.model.TextEffect
import com.zjys.marquee.ui.theme.rememberMarqueeFontFamily
import com.zjys.marquee.ui.theme.toComposeWeight
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private val RainbowPalette = listOf(
    Color(0xFFFF1744),
    Color(0xFFFF9100),
    Color(0xFFFFEA00),
    Color(0xFF00E676),
    Color(0xFF00E5FF),
    Color(0xFF2979FF),
    Color(0xFFD500F9),
    Color(0xFFFF1744)
)

private val bgBitmapCache = object : LinkedHashMap<String, ImageBitmap>(6, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ImageBitmap>?): Boolean =
        size > 6
}

fun clearBackgroundBitmapCache() {
    bgBitmapCache.clear()
}

fun loadBackgroundBitmap(context: Context, fileName: String?): ImageBitmap? {
    if (fileName.isNullOrBlank()) return null
    bgBitmapCache[fileName]?.let { return it }
    val file = File(File(context.filesDir, "bg_images"), fileName)
    if (!file.exists()) return null
    return runCatching {
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also {
            bgBitmapCache[fileName] = it
        }
    }.getOrNull()
}

@Immutable
data class CornerRadiiPx(
    val topLeft: Float = 0f,
    val topRight: Float = 0f,
    val bottomRight: Float = 0f,
    val bottomLeft: Float = 0f
) {
    companion object {
        val Zero = CornerRadiiPx()
        fun uniform(radiusPx: Float) = CornerRadiiPx(radiusPx, radiusPx, radiusPx, radiusPx)
    }
}

/**
 * Dynamically computes the device's fullscreen banner aspect ratio (long side / short side),
 * clamped gracefully so phones match their exact screen proportions while foldables stay usable.
 */
@Composable
fun rememberDeviceBannerAspectRatio(): Float {
    val cfg = LocalConfiguration.current
    val longSide = max(cfg.screenWidthDp, cfg.screenHeightDp).toFloat().coerceAtLeast(1f)
    val shortSide = min(cfg.screenWidthDp, cfg.screenHeightDp).toFloat().coerceAtLeast(1f)
    return (longSide / shortSide).coerceIn(1.25f, 2.35f)
}

/**
 * Reusable native-canvas renderer for freehand doodle strokes (Pen + Glowing Highlighter).
 *
 * Uses uniform aspect-preserving projection (`sourceAspectRatio`) so strokes NEVER stretch
 * or distort across preview cards, fullscreen displays, ultra-wide saved thumbnails, or foldables.
 */
fun drawDoodleStrokesOnNativeCanvas(
    nativeCanvas: android.graphics.Canvas,
    strokes: List<DoodleStroke>,
    canvasWidth: Float,
    canvasHeight: Float,
    sourceAspectRatio: Float,
    reusablePath: AndroidPath,
    penPaint: AndroidPaint,
    highlighterGlowPaint: AndroidPaint,
    highlighterCorePaint: AndroidPaint
) {
    if (strokes.isEmpty() || canvasWidth <= 1f || canvasHeight <= 1f) return
    val safeSourceAspect = sourceAspectRatio.coerceIn(0.5f, 4f)
    val targetAspect = canvasWidth / canvasHeight
    val (fitW, fitH) = if (targetAspect > safeSourceAspect) {
        (canvasHeight * safeSourceAspect) to canvasHeight
    } else {
        canvasWidth to (canvasWidth / safeSourceAspect)
    }
    val originX = (canvasWidth - fitW) / 2f
    val originY = (canvasHeight - fitH) / 2f
    val baseDim = fitH.coerceAtLeast(1f)

    for (stroke in strokes) {
        val pts = stroke.points
        if (pts.isEmpty()) continue

        val strokePx = (stroke.widthFraction * baseDim).coerceAtLeast(2f)
        reusablePath.reset()
        val firstX = originX + pts[0].x * fitW
        val firstY = originY + pts[0].y * fitH
        if (pts.size == 1) {
            reusablePath.moveTo(firstX, firstY)
            reusablePath.lineTo(firstX + 0.5f, firstY + 0.5f)
        } else {
            reusablePath.moveTo(firstX, firstY)
            for (i in 1 until pts.size) {
                val prevX = originX + pts[i - 1].x * fitW
                val prevY = originY + pts[i - 1].y * fitH
                val curX = originX + pts[i].x * fitW
                val curY = originY + pts[i].y * fitH
                reusablePath.quadTo(prevX, prevY, (prevX + curX) / 2f, (prevY + curY) / 2f)
            }
            val last = pts.last()
            reusablePath.lineTo(originX + last.x * fitW, originY + last.y * fitH)
        }

        when (stroke.brushType) {
            DoodleBrushType.PEN -> {
                penPaint.color = stroke.colorArgb
                penPaint.alpha = 255
                penPaint.strokeWidth = strokePx
                nativeCanvas.drawPath(reusablePath, penPaint)
            }

            DoodleBrushType.HIGHLIGHTER -> {
                val glowWidth = strokePx * 2.2f
                highlighterGlowPaint.color = stroke.colorArgb
                highlighterGlowPaint.alpha = 135
                highlighterGlowPaint.strokeWidth = glowWidth
                highlighterGlowPaint.maskFilter =
                    BlurMaskFilter((strokePx * 0.9f).coerceAtLeast(2f), BlurMaskFilter.Blur.NORMAL)
                nativeCanvas.drawPath(reusablePath, highlighterGlowPaint)

                highlighterCorePaint.color = stroke.colorArgb
                highlighterCorePaint.alpha = 215
                highlighterCorePaint.strokeWidth = strokePx * 1.15f
                nativeCanvas.drawPath(reusablePath, highlighterCorePaint)
            }
        }
    }
}

/**
 * Zero-recomposition 120Hz-ready Marquee renderer supporting:
 * - Solid, Gradient, Smooth Pulse, and Custom Background Images (center-cropped + dim scrim)
 * - Clean separated Fill/Stroke TextLayoutResults (zero Stroke leakage)
 * - Seamless TileMode.Repeated Rainbow Gradient
 * - Smoothstepped cosine text & background blinking
 * - Cached GPU dot-matrix mask (Circle / Square)
 * - Normalized freehand Doodle strokes (Pen & Glowing Highlighter)
 * - 360° rotating SweepGradient border light aligned to exact concentric per-corner radii
 */
@Composable
fun MarqueeCanvas(
    config: MarqueeConfig,
    modifier: Modifier = Modifier,
    customFonts: List<CustomFontEntry> = emptyList(),
    fontScaleMultiplier: Float = 1f,
    speedMultiplier: Float = 1f,
    isPaused: Boolean = false,
    animate: Boolean = true,
    cornerRadiiPx: CornerRadiiPx = CornerRadiiPx.Zero
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val effectiveText = config.text.ifEmpty { " " }
    val effectiveFontSize = (config.fontSizeSp * fontScaleMultiplier).sp
    val effectiveLetterSpacing = (config.letterSpacingSp * fontScaleMultiplier).sp
    val fontFamily = rememberMarqueeFontFamily(config = config, customFonts = customFonts)
    val fontWeight = if (config.customFontId != null) {
        FontWeight.Normal
    } else {
        config.fontWeight.toComposeWeight()
    }

    val bgImageBitmap = remember(config.backgroundImageFileName, config.backgroundStyle) {
        if (config.backgroundStyle == BackgroundStyle.IMAGE) {
            loadBackgroundBitmap(context, config.backgroundImageFileName)
        } else {
            null
        }
    }

    val baseTextStyle = remember(
        effectiveFontSize,
        effectiveLetterSpacing,
        fontFamily,
        fontWeight
    ) {
        TextStyle(
            fontSize = effectiveFontSize,
            letterSpacing = effectiveLetterSpacing,
            fontFamily = fontFamily,
            fontWeight = fontWeight
        )
    }

    val fillTextLayout = remember(effectiveText, baseTextStyle) {
        textMeasurer.measure(
            text = effectiveText,
            style = baseTextStyle,
            maxLines = 1,
            softWrap = false
        )
    }

    val outlineTextLayout = remember(effectiveText, baseTextStyle, config.textEffect) {
        if (config.textEffect == TextEffect.OUTLINE) {
            textMeasurer.measure(
                text = effectiveText,
                style = baseTextStyle,
                maxLines = 1,
                softWrap = false
            )
        } else {
            null
        }
    }

    val neonOuterStyle = remember(baseTextStyle, config.textColorArgb, fontScaleMultiplier) {
        baseTextStyle.copy(
            color = config.textColor,
            shadow = Shadow(
                color = config.textColor,
                offset = Offset.Zero,
                blurRadius = 36f * fontScaleMultiplier
            )
        )
    }

    val neonInnerStyle = remember(baseTextStyle, config.textColorArgb, fontScaleMultiplier) {
        baseTextStyle.copy(
            color = Color.White.copy(alpha = 0.72f),
            shadow = Shadow(
                color = config.textColor,
                offset = Offset.Zero,
                blurRadius = 14f * fontScaleMultiplier
            )
        )
    }

    val neonOuterLayout = remember(effectiveText, neonOuterStyle, config.textEffect) {
        if (config.textEffect == TextEffect.NEON) {
            textMeasurer.measure(
                text = effectiveText,
                style = neonOuterStyle,
                maxLines = 1,
                softWrap = false
            )
        } else {
            null
        }
    }

    val neonInnerLayout = remember(effectiveText, neonInnerStyle, config.textEffect) {
        if (config.textEffect == TextEffect.NEON) {
            textMeasurer.measure(
                text = effectiveText,
                style = neonInnerStyle,
                maxLines = 1,
                softWrap = false
            )
        } else {
            null
        }
    }

    val scrollDistancePx = remember { mutableFloatStateOf(0f) }
    val elapsedSeconds = remember { mutableFloatStateOf(0f) }

    val currentSpeedPx by rememberUpdatedState(
        with(density) { (config.speedDpPerSec * speedMultiplier).dp.toPx() }
    )
    val currentScrollMode by rememberUpdatedState(config.scrollMode)
    val currentNeedsClock by rememberUpdatedState(
        animate && (
            (config.scrollMode != ScrollMode.STATIC && config.speedDpPerSec > 0f) ||
                config.isBlinking ||
                config.backgroundStyle == BackgroundStyle.BLINK ||
                config.textEffect == TextEffect.RAINBOW ||
                config.borderLightEnabled
            )
    )

    LaunchedEffect(animate, isPaused) {
        if (!animate || isPaused) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                    if (currentNeedsClock) {
                        elapsedSeconds.floatValue += dt
                    }
                    if (currentScrollMode != ScrollMode.STATIC && currentSpeedPx > 0f) {
                        scrollDistancePx.floatValue += dt * currentSpeedPx
                    }
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    val latestConfig by rememberUpdatedState(config)
    val latestFillLayout by rememberUpdatedState(fillTextLayout)
    val latestOutlineLayout by rememberUpdatedState(outlineTextLayout)
    val latestNeonOuter by rememberUpdatedState(neonOuterLayout)
    val latestNeonInner by rememberUpdatedState(neonInnerLayout)
    val latestCornerRadii by rememberUpdatedState(cornerRadiiPx)
    val latestBgBitmap by rememberUpdatedState(bgImageBitmap)

    Spacer(
        modifier = modifier
            .clipToBounds()
            .drawWithCache {
                val dotMaskBitmap: ImageBitmap? = if (
                    config.dotMatrixStyle != DotMatrixStyle.NONE &&
                    size.width > 1f &&
                    size.height > 1f
                ) {
                    buildDotMatrixMask(
                        width = size.width.roundToInt().coerceAtMost(2400),
                        height = size.height.roundToInt().coerceAtMost(2400),
                        style = config.dotMatrixStyle,
                        densityFactor = config.dotMatrixDensity,
                        scaleMultiplier = fontScaleMultiplier,
                        density = this.density
                    )
                } else {
                    null
                }

                val outlineStrokeWidth = (4.5f * fontScaleMultiplier).dp.toPx()
                val outlineStroke = Stroke(width = outlineStrokeWidth, join = StrokeJoin.Round)
                val minGapPx = 80.dp.toPx() * fontScaleMultiplier

                // Pre-allocated native paints & paths for border light + doodle strokes
                val borderStrokePx = (4.2f * fontScaleMultiplier.coerceAtMost(1.6f)).dp.toPx()
                val borderGlowPx = borderStrokePx * 2.1f
                val borderMatrix = Matrix()
                val borderPath = AndroidPath()
                val borderRect = RectF()
                val borderCorePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = borderStrokePx
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                val borderGlowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = borderGlowPx
                    strokeJoin = AndroidPaint.Join.ROUND
                    maskFilter = BlurMaskFilter(borderStrokePx * 1.4f, BlurMaskFilter.Blur.NORMAL)
                }
                val doodlePath = AndroidPath()
                val doodlePenPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                val doodleHighlighterGlowPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                val doodleHighlighterCorePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    style = AndroidPaint.Style.STROKE
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }

                var cachedShaderColor = 0
                var cachedShaderW = -1f
                var cachedShaderH = -1f
                var borderShader: SweepGradient? = null

                onDrawBehind {
                    val cfg = latestConfig
                    val layout = latestFillLayout
                    val time = elapsedSeconds.floatValue
                    val dist = scrollDistancePx.floatValue

                    // 1. Background (Solid / Gradient / Smooth Pulse / Center-Cropped Image)
                    drawMarqueeBackground(cfg, latestBgBitmap, time, animate)

                    // 2. Smooth breathing text blink alpha
                    val textAlpha = if (cfg.isBlinking && animate) {
                        val raw = 0.5f + 0.5f * cos(2f * PI.toFloat() * cfg.blinkFrequencyHz * time)
                        val smooth = raw * raw * (3f - 2f * raw)
                        0.08f + 0.92f * smooth
                    } else {
                        1f
                    }

                    // 3. Text positioning & drawing
                    val textW = layout.size.width.toFloat()
                    val textH = layout.size.height.toFloat()
                    val y = (size.height - textH) / 2f

                    val drawAtX: (Float) -> Unit = { x ->
                        drawStyledText(
                            cfg = cfg,
                            fillLayout = layout,
                            outlineLayout = latestOutlineLayout,
                            neonOuter = latestNeonOuter,
                            neonInner = latestNeonInner,
                            outlineStroke = outlineStroke,
                            topLeft = Offset(x, y),
                            alpha = textAlpha,
                            elapsedSeconds = time
                        )
                    }

                    val renderTextBlock: DrawScope.() -> Unit = {
                        when (cfg.scrollMode) {
                            ScrollMode.STATIC -> {
                                val fitScale = if (textW > size.width * 0.92f && textW > 0f) {
                                    (size.width * 0.92f) / textW
                                } else {
                                    1f
                                }
                                if (fitScale < 0.999f) {
                                    scale(
                                        fitScale,
                                        fitScale,
                                        pivot = Offset(size.width / 2f, size.height / 2f)
                                    ) {
                                        drawAtX((size.width - textW) / 2f)
                                    }
                                } else {
                                    drawAtX((size.width - textW) / 2f)
                                }
                            }

                            ScrollMode.BOUNCE -> {
                                val margin = 20.dp.toPx()
                                val travel = abs(size.width - textW - margin * 2f).coerceAtLeast(1f)
                                val cycle = travel * 2f
                                val posInCycle = dist % cycle
                                val pingPong =
                                    if (posInCycle <= travel) posInCycle else cycle - posInCycle
                                val x = if (textW + margin * 2f <= size.width) {
                                    margin + pingPong
                                } else {
                                    margin - pingPong
                                }
                                drawAtX(x)
                            }

                            ScrollMode.RTL -> {
                                val gap = max(size.width * 0.45f, minGapPx)
                                val segment = (textW + gap).coerceAtLeast(1f)
                                val wrapped = dist % segment
                                var cursorX = size.width * 0.15f - wrapped
                                while (cursorX + textW < 0f) cursorX += segment
                                while (cursorX > size.width) cursorX -= segment
                                var x = cursorX - segment
                                while (x < size.width + textW) {
                                    if (x + textW >= -4f && x <= size.width + 4f) {
                                        drawAtX(x)
                                    }
                                    x += segment
                                }
                            }

                            ScrollMode.LTR -> {
                                val gap = max(size.width * 0.45f, minGapPx)
                                val segment = (textW + gap).coerceAtLeast(1f)
                                val wrapped = dist % segment
                                var x = -textW + wrapped - segment
                                while (x < size.width + textW) {
                                    if (x + textW >= -4f && x <= size.width + 4f) {
                                        drawAtX(x)
                                    }
                                    x += segment
                                }
                            }
                        }
                    }

                    if (cfg.isMirrored) {
                        scale(
                            scaleX = -1f,
                            scaleY = 1f,
                            pivot = Offset(size.width / 2f, size.height / 2f)
                        ) {
                            renderTextBlock()
                        }
                    } else {
                        renderTextBlock()
                    }

                    // 4. Cached dot-matrix overlay
                    if (dotMaskBitmap != null) {
                        drawImage(
                            image = dotMaskBitmap,
                            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        )
                    }

                    // 5. Freehand Doodle Overlay (uniform aspect-preserving, zero distortion)
                    if (cfg.doodleEnabled && cfg.doodleStrokes.isNotEmpty()) {
                        drawIntoCanvas { canvas ->
                            drawDoodleStrokesOnNativeCanvas(
                                nativeCanvas = canvas.nativeCanvas,
                                strokes = cfg.doodleStrokes,
                                canvasWidth = size.width,
                                canvasHeight = size.height,
                                sourceAspectRatio = cfg.doodleAspectRatio,
                                reusablePath = doodlePath,
                                penPaint = doodlePenPaint,
                                highlighterGlowPaint = doodleHighlighterGlowPaint,
                                highlighterCorePaint = doodleHighlighterCorePaint
                            )
                        }
                    }

                    // 6. 360° rotating neon border light aligned to exact concentric corners
                    if (cfg.borderLightEnabled && size.width > 4f && size.height > 4f) {
                        val accentArgb = cfg.borderLightColorArgb
                        if (borderShader == null ||
                            cachedShaderColor != accentArgb ||
                            cachedShaderW != size.width ||
                            cachedShaderH != size.height
                        ) {
                            val accent = cfg.borderLightColor
                            val colors = intArrayOf(
                                accent.copy(alpha = 0.22f).toArgb(),
                                accent.copy(alpha = 0.85f).toArgb(),
                                Color.White.copy(alpha = 0.96f).toArgb(),
                                accent.copy(alpha = 0.85f).toArgb(),
                                accent.copy(alpha = 0.22f).toArgb(),
                                accent.copy(alpha = 0.70f).toArgb(),
                                accent.copy(alpha = 0.22f).toArgb()
                            )
                            val positions = floatArrayOf(0f, 0.16f, 0.25f, 0.34f, 0.55f, 0.78f, 1f)
                            borderShader = SweepGradient(
                                size.width / 2f,
                                size.height / 2f,
                                colors,
                                positions
                            )
                            cachedShaderColor = accentArgb
                            cachedShaderW = size.width
                            cachedShaderH = size.height
                        }

                        val angle = (time * 95f) % 360f
                        borderMatrix.reset()
                        borderMatrix.setRotate(angle, size.width / 2f, size.height / 2f)
                        val activeShader = borderShader ?: return@onDrawBehind
                        activeShader.setLocalMatrix(borderMatrix)
                        borderCorePaint.shader = activeShader
                        borderGlowPaint.shader = activeShader

                        val inset = borderStrokePx / 2f
                        borderRect.set(
                            inset,
                            inset,
                            (size.width - inset).coerceAtLeast(inset + 1f),
                            (size.height - inset).coerceAtLeast(inset + 1f)
                        )
                        val radii = latestCornerRadii
                        val tl = (radii.topLeft - inset).coerceAtLeast(0f)
                        val tr = (radii.topRight - inset).coerceAtLeast(0f)
                        val br = (radii.bottomRight - inset).coerceAtLeast(0f)
                        val bl = (radii.bottomLeft - inset).coerceAtLeast(0f)
                        val cornerArray = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)

                        borderPath.reset()
                        borderPath.addRoundRect(borderRect, cornerArray, AndroidPath.Direction.CW)

                        drawIntoCanvas { canvas ->
                            borderGlowPaint.alpha = 150
                            canvas.nativeCanvas.drawPath(borderPath, borderGlowPaint)
                            borderCorePaint.alpha = 255
                            canvas.nativeCanvas.drawPath(borderPath, borderCorePaint)
                        }
                    }
                }
            }
    )
}

private fun DrawScope.drawMarqueeBackground(
    cfg: MarqueeConfig,
    bgImage: ImageBitmap?,
    elapsedSeconds: Float,
    animate: Boolean
) {
    when (cfg.backgroundStyle) {
        BackgroundStyle.SOLID -> drawRect(color = cfg.backgroundColor)
        BackgroundStyle.GRADIENT -> {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(cfg.backgroundColor, cfg.secondaryBackgroundColor),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
        }
        BackgroundStyle.BLINK -> {
            val fraction = if (animate) {
                val raw = 0.5f - 0.5f * cos(2f * PI.toFloat() * cfg.blinkFrequencyHz * elapsedSeconds)
                raw * raw * (3f - 2f * raw)
            } else {
                0f
            }
            drawRect(color = lerp(cfg.backgroundColor, cfg.secondaryBackgroundColor, fraction))
        }
        BackgroundStyle.IMAGE -> {
            drawRect(color = cfg.backgroundColor)
            if (bgImage != null && size.width > 1f && size.height > 1f) {
                val imgW = bgImage.width.toFloat()
                val imgH = bgImage.height.toFloat()
                val canvasAspect = size.width / size.height
                val imgAspect = imgW / imgH
                val zoom = cfg.backgroundImageZoom.coerceIn(1f, 4f)

                val (baseW, baseH) = if (imgAspect > canvasAspect) {
                    (imgH * canvasAspect) to imgH
                } else {
                    imgW to (imgW / canvasAspect)
                }

                val cropW = (baseW / zoom).coerceIn(1f, imgW)
                val cropH = (baseH / zoom).coerceIn(1f, imgH)
                val cropWInt = cropW.roundToInt().coerceIn(1, bgImage.width)
                val cropHInt = cropH.roundToInt().coerceIn(1, bgImage.height)

                val maxPanX = ((imgW - cropW) / 2f).coerceAtLeast(0f)
                val maxPanY = ((imgH - cropH) / 2f).coerceAtLeast(0f)

                val srcX = ((imgW - cropW) / 2f - cfg.backgroundImageOffsetX.coerceIn(-1f, 1f) * maxPanX)
                    .roundToInt()
                    .coerceIn(0, (bgImage.width - cropWInt).coerceAtLeast(0))
                val srcY = ((imgH - cropH) / 2f - cfg.backgroundImageOffsetY.coerceIn(-1f, 1f) * maxPanY)
                    .roundToInt()
                    .coerceIn(0, (bgImage.height - cropHInt).coerceAtLeast(0))

                drawImage(
                    image = bgImage,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(cropWInt, cropHInt),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                )
                if (cfg.backgroundImageDim > 0.01f) {
                    drawRect(color = Color.Black.copy(alpha = cfg.backgroundImageDim))
                }
            }
        }
    }
}

private fun DrawScope.drawStyledText(
    cfg: MarqueeConfig,
    fillLayout: TextLayoutResult,
    outlineLayout: TextLayoutResult?,
    neonOuter: TextLayoutResult?,
    neonInner: TextLayoutResult?,
    outlineStroke: Stroke,
    topLeft: Offset,
    alpha: Float,
    elapsedSeconds: Float
) {
    when (cfg.textEffect) {
        TextEffect.NONE -> {
            drawText(
                textLayoutResult = fillLayout,
                color = cfg.textColor,
                alpha = alpha,
                topLeft = topLeft,
                drawStyle = Fill
            )
        }

        TextEffect.NEON -> {
            if (neonOuter != null) {
                drawText(
                    textLayoutResult = neonOuter,
                    alpha = alpha,
                    topLeft = topLeft,
                    drawStyle = Fill
                )
            }
            if (neonInner != null) {
                drawText(
                    textLayoutResult = neonInner,
                    alpha = alpha,
                    topLeft = topLeft,
                    drawStyle = Fill
                )
            }
            drawText(
                textLayoutResult = fillLayout,
                color = cfg.textColor,
                alpha = alpha * 0.92f,
                topLeft = topLeft,
                drawStyle = Fill
            )
        }

        TextEffect.OUTLINE -> {
            if (outlineLayout != null) {
                drawText(
                    textLayoutResult = outlineLayout,
                    color = cfg.outlineColor,
                    alpha = alpha,
                    topLeft = topLeft,
                    drawStyle = outlineStroke
                )
            }
            drawText(
                textLayoutResult = fillLayout,
                color = cfg.textColor,
                alpha = alpha,
                topLeft = topLeft,
                drawStyle = Fill
            )
        }

        TextEffect.RAINBOW -> {
            val cycleW = size.width.coerceAtLeast(360f)
            val shift = (elapsedSeconds * 220f) % cycleW
            val rainbowBrush = Brush.linearGradient(
                colors = RainbowPalette,
                start = Offset(-shift, 0f),
                end = Offset(cycleW - shift, 0f),
                tileMode = TileMode.Repeated
            )
            drawText(
                textLayoutResult = fillLayout,
                brush = rainbowBrush,
                alpha = alpha,
                topLeft = topLeft,
                drawStyle = Fill
            )
        }
    }
}

private fun buildDotMatrixMask(
    width: Int,
    height: Int,
    style: DotMatrixStyle,
    densityFactor: Float,
    scaleMultiplier: Float,
    density: Float
): ImageBitmap {
    val maxDim = 960
    val scaleDown = max(width, height).let { if (it > maxDim) maxDim.toFloat() / it else 1f }
    val bmpW = (width * scaleDown).roundToInt().coerceAtLeast(16)
    val bmpH = (height * scaleDown).roundToInt().coerceAtLeast(16)

    val bitmap = ImageBitmap(bmpW, bmpH, ImageBitmapConfig.Argb8888)
    val canvas = Canvas(bitmap)

    val gridPaint = Paint().apply {
        color = Color(0xEA050507)
    }
    canvas.drawRect(0f, 0f, bmpW.toFloat(), bmpH.toFloat(), gridPaint)

    val holePaint = Paint().apply {
        color = Color.Transparent
        blendMode = BlendMode.Clear
        isAntiAlias = true
    }

    val baseCellDp = 11f - (densityFactor.coerceIn(0f, 1f) * 6.5f)
    val cellPx =
        (baseCellDp * density * scaleMultiplier.coerceAtMost(1.6f) * scaleDown).coerceAtLeast(4.5f)
    val radius = cellPx * 0.39f

    val cols = (bmpW / cellPx).toInt() + 1
    val rows = (bmpH / cellPx).toInt() + 1

    for (r in 0 until rows) {
        val cy = (r + 0.5f) * cellPx
        for (c in 0 until cols) {
            val cx = (c + 0.5f) * cellPx
            when (style) {
                DotMatrixStyle.CIRCLE -> {
                    canvas.drawCircle(Offset(cx, cy), radius, holePaint)
                }
                DotMatrixStyle.SQUARE -> {
                    val half = radius * 0.94f
                    canvas.drawRoundRect(
                        left = cx - half,
                        top = cy - half,
                        right = cx + half,
                        bottom = cy + half,
                        radiusX = half * 0.28f,
                        radiusY = half * 0.28f,
                        paint = holePaint
                    )
                }
                DotMatrixStyle.NONE -> Unit
            }
        }
    }

    return bitmap
}
