package com.zjys.marquee.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.ui.i18n.LocalStrings

@Composable
fun BackgroundImageCropDialog(
    config: MarqueeConfig,
    customFonts: List<CustomFontEntry>,
    onApplyCrop: (zoom: Float, offsetX: Float, offsetY: Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val deviceAspect = rememberDeviceBannerAspectRatio()

    var zoom by remember { mutableFloatStateOf(config.backgroundImageZoom.coerceIn(1f, 3.5f)) }
    var offsetX by remember { mutableFloatStateOf(config.backgroundImageOffsetX.coerceIn(-1f, 1f)) }
    var offsetY by remember { mutableFloatStateOf(config.backgroundImageOffsetY.coerceIn(-1f, 1f)) }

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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.bgCropDialogTitle,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                zoom = 1f
                                offsetX = 0f
                                offsetY = 0f
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = strings.resetDefaultsShort)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                        }
                    }
                }

                Text(
                    text = strings.bgCropHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Screen-aspect interactive framing preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(deviceAspect)
                        .clip(RoundedCornerShape(20.dp))
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            RoundedCornerShape(20.dp)
                        )
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                                val sensX = 2.2f / size.width.coerceAtLeast(1)
                                val sensY = 2.2f / size.height.coerceAtLeast(1)
                                offsetX = (offsetX + pan.x * sensX).coerceIn(-1f, 1f)
                                offsetY = (offsetY + pan.y * sensY).coerceIn(-1f, 1f)
                            }
                        }
                ) {
                    MarqueeCanvas(
                        config = config.copy(
                            backgroundStyle = BackgroundStyle.IMAGE,
                            backgroundImageZoom = zoom,
                            backgroundImageOffsetX = offsetX,
                            backgroundImageOffsetY = offsetY,
                            scrollMode = ScrollMode.STATIC
                        ),
                        customFonts = customFonts,
                        fontScaleMultiplier = 0.7f,
                        animate = false,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Subtle rule-of-thirds crop guide grid
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val guideColor = Color.White.copy(alpha = 0.28f)
                        val sw = 1.dp.toPx()
                        drawLine(guideColor, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), sw)
                        drawLine(guideColor, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), sw)
                        drawLine(guideColor, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), sw)
                        drawLine(guideColor, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), sw)
                    }
                }

                LabeledSlider(
                    title = strings.bgCropZoom,
                    value = zoom,
                    valueRange = 1f..3.5f,
                    valueLabel = "${"%.1f".format(zoom)}x",
                    onValueChange = { zoom = it }
                )

                Button(
                    onClick = { onApplyCrop(zoom, offsetX, offsetY) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.apply)
                }
            }
        }
    }
}
