package com.zjys.marquee.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MarqueeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledBlack: Boolean = false,
    dynamicColor: Boolean = true,
    seedColor: Color = Color(0xFF6750A4),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> buildDarkSchemeFromSeed(seedColor)
        else -> buildLightSchemeFromSeed(seedColor)
    }

    val colorScheme = if (darkTheme && amoledBlack) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceDim = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0D),
            surfaceContainer = Color(0xFF121216),
            surfaceContainerHigh = Color(0xFF1A1A20),
            surfaceContainerHighest = Color(0xFF23232B)
        )
    } else {
        baseScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = ExpressiveShapes,
        content = content
    )
}

private fun tone(hue: Float, sat: Float, light: Float): Color {
    val hsl = floatArrayOf(
        ((hue % 360f) + 360f) % 360f,
        sat.coerceIn(0f, 1f),
        light.coerceIn(0f, 1f)
    )
    return Color(ColorUtils.HSLToColor(hsl))
}

private fun buildDarkSchemeFromSeed(seed: Color): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val h = hsl[0]
    val s = hsl[1].coerceAtLeast(0.32f)
    val neutralSat = (s * 0.14f).coerceAtMost(0.14f)

    return darkColorScheme(
        primary = tone(h, s.coerceAtMost(0.85f), 0.78f),
        onPrimary = tone(h, s, 0.14f),
        primaryContainer = tone(h, (s * 0.75f).coerceAtLeast(0.25f), 0.28f),
        onPrimaryContainer = tone(h, s, 0.92f),
        secondary = tone(h + 18f, s * 0.45f, 0.76f),
        onSecondary = tone(h + 18f, s * 0.45f, 0.16f),
        secondaryContainer = tone(h + 18f, s * 0.40f, 0.25f),
        onSecondaryContainer = tone(h + 18f, s * 0.50f, 0.90f),
        tertiary = tone(h + 54f, s * 0.65f, 0.76f),
        onTertiary = tone(h + 54f, s * 0.65f, 0.16f),
        tertiaryContainer = tone(h + 54f, s * 0.50f, 0.28f),
        onTertiaryContainer = tone(h + 54f, s * 0.65f, 0.92f),
        background = tone(h, neutralSat, 0.06f),
        onBackground = tone(h, neutralSat * 0.5f, 0.92f),
        surface = tone(h, neutralSat, 0.06f),
        onSurface = tone(h, neutralSat * 0.5f, 0.92f),
        surfaceVariant = tone(h, neutralSat * 1.4f, 0.22f),
        onSurfaceVariant = tone(h, neutralSat * 1.2f, 0.76f),
        surfaceContainerLowest = tone(h, neutralSat, 0.04f),
        surfaceContainerLow = tone(h, neutralSat, 0.09f),
        surfaceContainer = tone(h, neutralSat * 1.1f, 0.12f),
        surfaceContainerHigh = tone(h, neutralSat * 1.2f, 0.16f),
        surfaceContainerHighest = tone(h, neutralSat * 1.3f, 0.20f),
        outline = tone(h, neutralSat * 1.2f, 0.52f),
        outlineVariant = tone(h, neutralSat * 1.2f, 0.24f)
    )
}

private fun buildLightSchemeFromSeed(seed: Color): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed.toArgb(), hsl)
    val h = hsl[0]
    val s = hsl[1].coerceAtLeast(0.36f)
    val neutralSat = (s * 0.12f).coerceAtMost(0.12f)

    return lightColorScheme(
        primary = tone(h, s.coerceAtMost(0.85f), 0.38f),
        onPrimary = Color.White,
        primaryContainer = tone(h, (s * 0.85f).coerceAtLeast(0.35f), 0.89f),
        onPrimaryContainer = tone(h, s, 0.14f),
        secondary = tone(h + 18f, s * 0.42f, 0.40f),
        onSecondary = Color.White,
        secondaryContainer = tone(h + 18f, s * 0.48f, 0.88f),
        onSecondaryContainer = tone(h + 18f, s * 0.48f, 0.16f),
        tertiary = tone(h + 54f, s * 0.60f, 0.40f),
        onTertiary = Color.White,
        tertiaryContainer = tone(h + 54f, s * 0.65f, 0.89f),
        onTertiaryContainer = tone(h + 54f, s * 0.60f, 0.15f),
        background = tone(h, neutralSat, 0.98f),
        onBackground = tone(h, neutralSat, 0.11f),
        surface = tone(h, neutralSat, 0.98f),
        onSurface = tone(h, neutralSat, 0.11f),
        surfaceVariant = tone(h, neutralSat * 1.4f, 0.90f),
        onSurfaceVariant = tone(h, neutralSat * 1.2f, 0.32f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = tone(h, neutralSat, 0.96f),
        surfaceContainer = tone(h, neutralSat * 1.1f, 0.94f),
        surfaceContainerHigh = tone(h, neutralSat * 1.2f, 0.91f),
        surfaceContainerHighest = tone(h, neutralSat * 1.3f, 0.88f),
        outline = tone(h, neutralSat * 1.2f, 0.48f),
        outlineVariant = tone(h, neutralSat * 1.2f, 0.82f)
    )
}
