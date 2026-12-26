package com.zjys.marquee

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zjys.marquee.model.AppDestination
import com.zjys.marquee.model.AppThemeMode
import com.zjys.marquee.ui.components.EdgeFadeOverlays
import com.zjys.marquee.ui.components.FloatingBottomNavigation
import com.zjys.marquee.ui.i18n.LocalStrings
import com.zjys.marquee.ui.i18n.ProvideAppStrings
import com.zjys.marquee.ui.screens.FullscreenMarqueeScreen
import com.zjys.marquee.ui.screens.MarqueeEditorScreen
import com.zjys.marquee.ui.screens.SavedLibraryScreen
import com.zjys.marquee.ui.screens.SettingsScreen
import com.zjys.marquee.ui.theme.MarqueeTheme
import com.zjys.marquee.viewmodel.MarqueeFeedback
import com.zjys.marquee.viewmodel.MarqueeViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        requestHighestRefreshRateMode()

        setContent {
            val viewModel: MarqueeViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = when (state.settings.themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            ProvideAppStrings(language = state.settings.language) {
                MarqueeTheme(
                    darkTheme = darkTheme,
                    amoledBlack = state.settings.amoledBlack,
                    dynamicColor = state.settings.useDynamicColors,
                    seedColor = state.settings.activeSeedColor
                ) {
                    MarqueeAppShell(viewModel = viewModel)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun requestHighestRefreshRateMode() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                windowManager.defaultDisplay
            } ?: return

            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate } ?: return

            val params = window.attributes
            params.preferredDisplayModeId = bestMode.modeId
            params.preferredRefreshRate = bestMode.refreshRate
            window.attributes = params
        }
    }
}

@Composable
private fun MarqueeAppShell(viewModel: MarqueeViewModel) {
    val strings = LocalStrings.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(viewModel, strings) {
        viewModel.feedback.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is MarqueeFeedback.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is MarqueeFeedback.DeletedSaved -> {
                    val result = snackbarHostState.showSnackbar(
                        message = strings.deletedToast(event.item.displayTitle),
                        actionLabel = strings.undoAction,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDeleteSaved(event.item, event.previousIndex)
                    }
                }
            }
        }
    }

    // Predictive Back Gesture from non-home tabs back to MARQUEE
    var tabBackProgress by remember { mutableFloatStateOf(0f) }
    var tabBackEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(
        enabled = !state.isFullscreen && state.currentDestination != AppDestination.MARQUEE
    ) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                tabBackProgress = backEvent.progress
                tabBackEdge = backEvent.swipeEdge
            }
            tabBackProgress = 0f
            viewModel.navigate(AppDestination.MARQUEE)
        } catch (_: CancellationException) {
            tabBackProgress = 0f
        }
    }

    val tabCorner = (tabBackProgress * 28f).dp
    val tabScale = 1f - (tabBackProgress * 0.08f)
    val tabShiftDir = if (tabBackEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = tabScale
                    scaleY = tabScale
                    translationX = tabBackProgress * 28.dp.toPx() * tabShiftDir
                    alpha = 1f - (tabBackProgress * 0.18f)
                }
                .clip(RoundedCornerShape(tabCorner))
        ) {
            // Directional Shared-Axis X Slide + Smooth Fade between tabs
            AnimatedContent(
                targetState = state.currentDestination,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    val enterSpec = slideInHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 4 else -fullWidth / 4 }
                    ) + fadeIn(animationSpec = tween(220))
                    val exitSpec = slideOutHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> if (forward) -fullWidth / 4 else fullWidth / 4 }
                    ) + fadeOut(animationSpec = tween(170))
                    enterSpec togetherWith exitSpec
                },
                label = "DestinationTransition"
            ) { dest ->
                when (dest) {
                    AppDestination.MARQUEE -> MarqueeEditorScreen(
                        state = state,
                        onUpdateConfig = viewModel::updateConfig,
                        onUpdateDoodleStrokes = viewModel::updateDoodleStrokes,
                        onImportBackgroundImage = viewModel::importBackgroundImage,
                        onClearBackgroundImage = viewModel::clearBackgroundImage,
                        onTogglePreviewPause = viewModel::togglePreviewPaused,
                        onSaveAsNew = viewModel::saveCurrentAsNew,
                        onOverwriteSaved = viewModel::overwriteEditingSaved,
                        onAddQuickSymbol = viewModel::addQuickSymbol,
                        onRemoveQuickSymbol = viewModel::removeQuickSymbol,
                        onResetQuickSymbols = viewModel::resetQuickSymbols,
                        onImportCustomFont = viewModel::importCustomFont,
                        onRemoveCustomFont = viewModel::removeCustomFont,
                        onEnterFullscreen = { viewModel.enterFullscreen() }
                    )

                    AppDestination.SAVED -> SavedLibraryScreen(
                        state = state,
                        onSearchChange = viewModel::updateSearchQuery,
                        onToggleShowTemplates = viewModel::toggleShowTemplates,
                        onApplyTemplate = viewModel::applyTemplate,
                        onApplySaved = viewModel::applySavedToEditor,
                        onPlaySavedDirect = { idx -> viewModel.enterFullscreen(savedItemIndex = idx) },
                        onTogglePin = viewModel::togglePin,
                        onRenameSaved = viewModel::renameSaved,
                        onReorderSaved = viewModel::reorderSaved,
                        onDeleteSaved = viewModel::deleteSaved
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        settings = state.settings,
                        savedCount = state.savedList.size,
                        onUpdateSettings = viewModel::updateSettings,
                        onExportBackupJson = viewModel::exportBackupJsonAsync,
                        onImportBackupJson = viewModel::importBackupJson,
                        onNotify = { msg ->
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                            }
                        },
                        onResetDefaults = viewModel::resetToDefaults
                    )
                }
            }

            EdgeFadeOverlays(
                surfaceColor = MaterialTheme.colorScheme.background,
                showTop = state.currentDestination != AppDestination.MARQUEE,
                showBottom = true
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp, start = 16.dp, end = 16.dp)
            )

            FloatingBottomNavigation(
                currentDestination = state.currentDestination,
                hapticEnabled = state.settings.hapticEnabled,
                onSelectDestination = viewModel::navigate,
                onPlayFullscreen = { viewModel.enterFullscreen() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        AnimatedVisibility(
            visible = state.isFullscreen,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(180))
        ) {
            FullscreenMarqueeScreen(
                config = state.activeFullscreenConfig,
                settings = state.settings,
                hasSavedPresets = state.savedList.isNotEmpty(),
                onCycleSaved = viewModel::cycleFullscreenSaved,
                onDismiss = viewModel::exitFullscreen
            )
        }
    }
}
