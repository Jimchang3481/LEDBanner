package com.zjys.marquee.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Top and bottom Edge-to-Edge vertical fade overlays so scrolled content smoothly dissolves
 * beneath the transparent status bar and the floating bottom navigation island.
 */
@Composable
fun BoxScope.EdgeFadeOverlays(
    surfaceColor: Color = MaterialTheme.colorScheme.background,
    topExtraHeight: Dp = 26.dp,
    bottomExtraHeight: Dp = 104.dp,
    showTop: Boolean = true,
    showBottom: Boolean = true
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    if (showTop) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(statusBarTop + topExtraHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to surfaceColor,
                        0.45f to surfaceColor.copy(alpha = 0.88f),
                        0.78f to surfaceColor.copy(alpha = 0.38f),
                        1.0f to Color.Transparent
                    )
                )
        )
    }

    if (showBottom) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(navBarBottom + bottomExtraHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.32f to surfaceColor.copy(alpha = 0.45f),
                        0.68f to surfaceColor.copy(alpha = 0.90f),
                        1.0f to surfaceColor
                    )
                )
        )
    }
}
