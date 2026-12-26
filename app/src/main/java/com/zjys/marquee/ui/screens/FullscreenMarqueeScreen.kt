package com.zjys.marquee.ui.screens

import android.content.pm.ActivityInfo
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import android.view.WindowManager
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.zjys.marquee.model.AppSettings
import com.zjys.marquee.model.FullscreenExitMode
import com.zjys.marquee.model.FullscreenOrientation
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.ui.components.CornerRadiiPx
import com.zjys.marquee.ui.components.MarqueeCanvas
import com.zjys.marquee.ui.i18n.LocalStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FullscreenMarqueeScreen(
    config: MarqueeConfig,
    settings: AppSettings,
    hasSavedPresets: Boolean,
    onCycleSaved: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val activity = context as? ComponentActivity
    val window = activity?.window
    val haptic = LocalHapticFeedback.current

    var isPaused by remember { mutableStateOf(false) }
    var speedOffset by remember(config) { mutableFloatStateOf(0f) }
    var maxBrightnessActive by remember { mutableStateOf(settings.autoMaxBrightness) }
    var isScreenLocked by remember {
        mutableStateOf(settings.fullscreenExitMode == FullscreenExitMode.LOCK_BUTTON)
    }
    var showHud by remember { mutableStateOf(false) }
    var showHintBanner by remember { mutableStateOf(true) }

    // Read real hardware display rounded corners (Android 12+ RoundedCorner API), refreshed on layout/rotation
    var screenCornerRadii by remember { mutableStateOf(readHardwareCornerRadii(view)) }
    DisposableEffect(view, configuration.orientation) {
        screenCornerRadii = readHardwareCornerRadii(view)
        val layoutListener = View.OnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            val updated = readHardwareCornerRadii(v)
            if (updated != screenCornerRadii) {
                screenCornerRadii = updated
            }
        }
        view.addOnLayoutChangeListener(layoutListener)
        onDispose {
            view.removeOnLayoutChangeListener(layoutListener)
        }
    }

    // Interactive Predictive Back state
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backSwipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = !isScreenLocked) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                backProgress = backEvent.progress
                backSwipeEdge = backEvent.swipeEdge
            }
            onDismiss()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    LaunchedEffect(Unit) {
        delay(2200L)
        showHintBanner = false
    }

    LaunchedEffect(showHud, isScreenLocked) {
        if (showHud) {
            delay(4000L)
            showHud = false
        }
    }

    // Orientation + Keep Screen On + System Bars Immersion
    DisposableEffect(settings.fullscreenOrientation, settings.keepScreenOn) {
        val originalOrientation =
            activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

        activity?.requestedOrientation = when (settings.fullscreenOrientation) {
            FullscreenOrientation.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            FullscreenOrientation.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            FullscreenOrientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }

        window?.let { w ->
            if (settings.keepScreenOn) {
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            WindowCompat.getInsetsController(w, w.decorView).apply {
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        onDispose {
            activity?.requestedOrientation = originalOrientation
            window?.let { w ->
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                WindowCompat.getInsetsController(w, w.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                val params = w.attributes
                params.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                w.attributes = params
            }
        }
    }

    LaunchedEffect(maxBrightnessActive) {
        window?.let { w ->
            val params = w.attributes
            params.screenBrightness = if (maxBrightnessActive) {
                1.0f
            } else {
                WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
            w.attributes = params
        }
    }

    val liveConfig = remember(config, speedOffset) {
        config.copy(speedDpPerSec = (config.speedDpPerSec + speedOffset).coerceIn(0f, 500f))
    }

    val backCornerDp = (backProgress * 32f).dp
    val backCornerPx = with(density) { backCornerDp.toPx() }
    val effectiveCornerRadii = CornerRadiiPx(
        topLeft = max(screenCornerRadii.topLeft, backCornerPx),
        topRight = max(screenCornerRadii.topRight, backCornerPx),
        bottomRight = max(screenCornerRadii.bottomRight, backCornerPx),
        bottomLeft = max(screenCornerRadii.bottomLeft, backCornerPx)
    )

    val scaleFactor = 1f - (backProgress * 0.14f)
    val shiftDirection = if (backSwipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (1f - backProgress * 0.65f).coerceIn(0.25f, 1f)))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleFactor
                    scaleY = scaleFactor
                    translationX = backProgress * 44.dp.toPx() * shiftDirection
                }
                .clip(RoundedCornerShape(backCornerDp))
                .pointerInput(settings.fullscreenExitMode, isScreenLocked) {
                    detectTapGestures(
                        onTap = {
                            if (isScreenLocked) {
                                showHud = !showHud
                                return@detectTapGestures
                            }
                            if (settings.fullscreenExitMode == FullscreenExitMode.SINGLE_TAP) {
                                onDismiss()
                            } else {
                                showHud = !showHud
                            }
                        },
                        onDoubleTap = {
                            if (!isScreenLocked && settings.fullscreenExitMode == FullscreenExitMode.DOUBLE_TAP) {
                                if (settings.hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onDismiss()
                            }
                        },
                        onLongPress = {
                            if (!isScreenLocked && settings.fullscreenExitMode == FullscreenExitMode.LONG_PRESS) {
                                if (settings.hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onDismiss()
                            }
                        }
                    )
                }
        ) {
            MarqueeCanvas(
                config = liveConfig,
                customFonts = settings.customFonts,
                fontScaleMultiplier = 2.15f,
                speedMultiplier = 1.65f,
                isPaused = isPaused,
                cornerRadiiPx = effectiveCornerRadii,
                modifier = Modifier.fillMaxSize()
            )

            // Entry gesture hint banner
            AnimatedVisibility(
                visible = showHintBanner && !showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 20.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = strings.exitModeLabels[settings.fullscreenExitMode]?.second
                            ?: settings.fullscreenExitMode.hint,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // Floating Quick-Control HUD
            AnimatedVisibility(
                visible = showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isScreenLocked) {
                            IconButton(
                                onClick = {
                                    isScreenLocked = false
                                    showHud = true
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = strings.unlockScreen,
                                    tint = Color(0xFFFFD54F)
                                )
                            }
                            Text(
                                text = strings.lockedTapToUnlock,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(end = 10.dp)
                            )
                        } else {
                            IconButton(onClick = { isPaused = !isPaused }) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "繼續" else "暫停",
                                    tint = Color.White
                                )
                            }

                            IconButton(onClick = { speedOffset = (speedOffset - 30f).coerceAtLeast(-config.speedDpPerSec) }) {
                                Icon(Icons.Rounded.Remove, contentDescription = "減速", tint = Color.White)
                            }
                            Text(
                                text = "${liveConfig.speedDpPerSec.roundToInt()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            IconButton(onClick = { speedOffset += 30f }) {
                                Icon(Icons.Rounded.Add, contentDescription = "加速", tint = Color.White)
                            }

                            IconButton(onClick = { maxBrightnessActive = !maxBrightnessActive }) {
                                Icon(
                                    imageVector = if (maxBrightnessActive) {
                                        Icons.Rounded.BrightnessHigh
                                    } else {
                                        Icons.Rounded.BrightnessMedium
                                    },
                                    contentDescription = "切換最大亮度",
                                    tint = if (maxBrightnessActive) Color(0xFFFFEB3B) else Color.White
                                )
                            }

                            if (hasSavedPresets) {
                                IconButton(onClick = { onCycleSaved(-1) }) {
                                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一筆收藏", tint = Color.White)
                                }
                                IconButton(onClick = { onCycleSaved(1) }) {
                                    Icon(Icons.Rounded.SkipNext, contentDescription = "下一筆收藏", tint = Color.White)
                                }
                            }

                            IconButton(onClick = { isScreenLocked = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.LockOpen,
                                    contentDescription = strings.lockScreen,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(onClick = onDismiss) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.exitFullscreen,
                                    tint = Color(0xFFFF8A80)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun readHardwareCornerRadii(view: View): CornerRadiiPx {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return CornerRadiiPx.Zero
    val insets = view.rootWindowInsets ?: return CornerRadiiPx.Zero
    return CornerRadiiPx(
        topLeft = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat() ?: 0f,
        topRight = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius?.toFloat() ?: 0f,
        bottomRight = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.toFloat() ?: 0f,
        bottomLeft = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat() ?: 0f
    )
}
