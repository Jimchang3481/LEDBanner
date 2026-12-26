package com.zjys.marquee.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.zjys.marquee.ui.i18n.LocalStrings

/**
 * Rebuilt HSV Color Picker with consistent HSV conversion (fixes v1.0 HSL/HSV mismatch),
 * both tap and drag gestures, and live HEX code input.
 */
@Composable
fun ColorPickerDialog(
    initialColor: Color,
    title: String? = null,
    onColorSelected: (Color) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val resolvedTitle = title ?: strings.customColorTitle
    val initialHsv = remember(initialColor) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColor.toArgb(), arr)
        arr
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    val selectedColor = Color.hsv(hue, sat, value)

    var hexInput by remember { mutableStateOf(formatHex(selectedColor)) }
    var hexError by remember { mutableStateOf(false) }

    fun syncHexFromHsv(h: Float, s: Float, v: Float) {
        hexInput = formatHex(Color.hsv(h, s, v))
        hexError = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(resolvedTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                // Saturation / Value panel (supports both tap and drag)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(18.dp)
                        )
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    sat = (pos.x / size.width).coerceIn(0f, 1f)
                                    value = (1f - pos.y / size.height).coerceIn(0f, 1f)
                                    syncHexFromHsv(hue, sat, value)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                    value = (1f - change.position.y / size.height).coerceIn(0f, 1f)
                                    syncHexFromHsv(hue, sat, value)
                                }
                            }
                    ) {
                        drawRect(
                            Brush.horizontalGradient(
                                colors = listOf(Color.White, Color.hsv(hue, 1f, 1f))
                            )
                        )
                        drawRect(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black)
                            )
                        )
                        val cx = sat * size.width
                        val cy = (1f - value) * size.height
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.4f),
                            radius = 11.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 9.dp.toPx(),
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // Hue rainbow bar (supports both tap and drag)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { pos ->
                                    hue = ((pos.x / size.width).coerceIn(0f, 1f)) * 360f
                                    syncHexFromHsv(hue, sat, value)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                                    syncHexFromHsv(hue, sat, value)
                                }
                            }
                    ) {
                        drawRect(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red
                                )
                            )
                        )
                        val x = (hue / 360f) * size.width
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset((x - 4.dp.toPx()).coerceIn(0f, size.width - 8.dp.toPx()), 2.dp.toPx()),
                            size = Size(8.dp.toPx(), size.height - 4.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                }

                // Preview swatch + HEX input
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(selectedColor)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val cleaned = raw.uppercase().take(7)
                            hexInput = cleaned
                            val parsed = parseHexColor(cleaned)
                            if (parsed != null) {
                                val arr = FloatArray(3)
                                android.graphics.Color.colorToHSV(parsed.toArgb(), arr)
                                hue = arr[0]
                                sat = arr[1]
                                value = arr[2]
                                hexError = false
                            } else {
                                hexError = true
                            }
                        },
                        label = { Text(strings.hexCodeLabel) },
                        singleLine = true,
                        isError = hexError,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onColorSelected(selectedColor) },
                shape = CircleShape
            ) {
                Text(strings.apply)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

private fun formatHex(color: Color): String {
    val rgb = color.toArgb() and 0x00FFFFFF
    return "#%06X".format(rgb)
}

private fun parseHexColor(input: String): Color? {
    val trimmed = input.trim().removePrefix("#")
    if (trimmed.length != 6) return null
    val rgb = trimmed.toIntOrNull(16) ?: return null
    return Color(0xFF000000.toInt() or rgb)
}
