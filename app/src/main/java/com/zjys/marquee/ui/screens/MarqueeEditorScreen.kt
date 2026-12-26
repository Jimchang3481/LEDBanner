package com.zjys.marquee.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.DoodleStroke
import com.zjys.marquee.model.DotMatrixStyle
import com.zjys.marquee.model.EmojiCatalog
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.MarqueeFontId
import com.zjys.marquee.model.MarqueeUiState
import com.zjys.marquee.model.PresetBackgroundColors
import com.zjys.marquee.model.PresetTextColors
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.model.TextEffect
import com.zjys.marquee.ui.components.BackgroundImageCropDialog
import com.zjys.marquee.ui.components.ColorPickerDialog
import com.zjys.marquee.ui.components.ColorSwatchPicker
import com.zjys.marquee.ui.components.CornerRadiiPx
import com.zjys.marquee.ui.components.DoodleEditorDialog
import com.zjys.marquee.ui.components.ExpressiveSectionCard
import com.zjys.marquee.ui.components.LabeledSlider
import com.zjys.marquee.ui.components.MarqueeCanvas
import com.zjys.marquee.ui.components.SettingsSwitchRow
import com.zjys.marquee.ui.components.rememberDeviceBannerAspectRatio
import com.zjys.marquee.ui.i18n.LocalStrings
import com.zjys.marquee.ui.theme.toFontFamily
import kotlin.math.roundToInt

private enum class EditorTab {
    CONTENT,
    STYLE,
    MOTION,
    BACKGROUND
}

private enum class ColorTarget(val index: Int) {
    TEXT(0),
    OUTLINE(1),
    BG_PRIMARY(2),
    BG_SECONDARY(3),
    BORDER_LIGHT(4)
}

@Composable
fun MarqueeEditorScreen(
    state: MarqueeUiState,
    onUpdateConfig: ((MarqueeConfig) -> MarqueeConfig) -> Unit,
    onUpdateDoodleStrokes: (List<DoodleStroke>, Float) -> Unit,
    onImportBackgroundImage: (Uri, () -> Unit) -> Unit,
    onClearBackgroundImage: () -> Unit,
    onTogglePreviewPause: () -> Unit,
    onSaveAsNew: (String) -> Unit,
    onOverwriteSaved: () -> Unit,
    onAddQuickSymbol: (String) -> Unit,
    onRemoveQuickSymbol: (String) -> Unit,
    onResetQuickSymbols: () -> Unit,
    onImportCustomFont: (Uri) -> Unit,
    onRemoveCustomFont: (String) -> Unit,
    onEnterFullscreen: () -> Unit
) {
    val strings = LocalStrings.current
    val config = state.config
    val hapticEnabled = state.settings.hapticEnabled
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val deviceAspect = rememberDeviceBannerAspectRatio()
    val previewCornerPx = with(density) { 24.dp.toPx() }

    var selectedTab by rememberSaveable { mutableStateOf(EditorTab.CONTENT) }
    var activeColorTarget by remember { mutableStateOf<ColorTarget?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSymbolSheet by remember { mutableStateOf(false) }
    var showDoodleStudio by remember { mutableStateOf(false) }
    var showBgCropDialog by remember { mutableStateOf(false) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportCustomFont(uri)
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportBackgroundImage(uri) { showBgCropDialog = true }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Sticky header + live preview + category selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (state.editingSavedId != null) {
                        val savedName = state.savedList
                            .firstOrNull { it.id == state.editingSavedId }
                            ?.displayTitle
                        if (savedName != null) {
                            Text(
                                text = "${strings.editingPrefix}$savedName",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.editingSavedId != null) {
                        FilledTonalIconButton(
                            onClick = {
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onOverwriteSaved()
                            }
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = strings.saveUpdateCurrent)
                        }
                    }
                    FilledTonalIconButton(
                        onClick = {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            showSaveDialog = true
                        }
                    ) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = strings.addToSaved)
                    }
                }
            }

            // Sticky Live Preview Card matched dynamically to device screen proportions
            Surface(
                shape = RoundedCornerShape(24.dp),
                tonalElevation = 2.dp,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(deviceAspect)
                    .heightIn(min = 132.dp, max = 196.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MarqueeCanvas(
                        config = config,
                        customFonts = state.settings.customFonts,
                        fontScaleMultiplier = 0.85f,
                        speedMultiplier = 0.85f,
                        isPaused = state.isPreviewPaused,
                        cornerRadiiPx = CornerRadiiPx.uniform(previewCornerPx),
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { onEnterFullscreen() }
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PreviewMiniPillButton(
                            icon = Icons.Rounded.Brush,
                            contentDescription = strings.openDoodleStudio,
                            active = config.doodleEnabled && config.doodleStrokes.isNotEmpty(),
                            onClick = { showDoodleStudio = true }
                        )
                        PreviewMiniPillButton(
                            icon = if (state.isPreviewPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = if (state.isPreviewPaused) strings.resumePreview else strings.pausePreview,
                            active = state.isPreviewPaused,
                            onClick = onTogglePreviewPause
                        )
                        PreviewMiniPillButton(
                            icon = Icons.Rounded.Flip,
                            contentDescription = strings.mirrorFlip,
                            active = config.isMirrored,
                            onClick = { onUpdateConfig { it.copy(isMirrored = !it.isMirrored) } }
                        )
                        PreviewMiniPillButton(
                            icon = Icons.Rounded.Fullscreen,
                            contentDescription = strings.fullscreenDisplay,
                            active = false,
                            onClick = onEnterFullscreen
                        )
                    }
                }
            }

            // Pill Category Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabLabels = mapOf(
                    EditorTab.CONTENT to strings.tabContent,
                    EditorTab.STYLE to strings.tabStyle,
                    EditorTab.MOTION to strings.tabMotion,
                    EditorTab.BACKGROUND to strings.tabBackground
                )
                EditorTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Surface(
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = if (!selected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        } else {
                            null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                selectedTab = tab
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tabLabels[tab].orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        // Scrollable controls area with soft top fade right beneath sticky header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "EditorTabContent"
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Spacer(Modifier.height(10.dp))

                    when (tab) {
                        EditorTab.CONTENT -> ContentTabControls(
                            config = config,
                            quickSymbols = state.settings.quickSymbols,
                            customFonts = state.settings.customFonts,
                            hapticEnabled = hapticEnabled,
                            onUpdateConfig = onUpdateConfig,
                            onOpenMoreSymbols = { showSymbolSheet = true },
                            onRequestImportFont = {
                                fontPickerLauncher.launch(
                                    arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*")
                                )
                            },
                            onRemoveCustomFont = onRemoveCustomFont
                        )
                        EditorTab.STYLE -> StyleTabControls(
                            config = config,
                            hapticEnabled = hapticEnabled,
                            onUpdateConfig = onUpdateConfig,
                            onOpenDoodleStudio = { showDoodleStudio = true },
                            onPickColor = { activeColorTarget = it }
                        )
                        EditorTab.MOTION -> MotionTabControls(
                            config = config,
                            hapticEnabled = hapticEnabled,
                            onUpdateConfig = onUpdateConfig
                        )
                        EditorTab.BACKGROUND -> BackgroundTabControls(
                            config = config,
                            hapticEnabled = hapticEnabled,
                            onUpdateConfig = onUpdateConfig,
                            onPickBgImage = {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onAdjustBgCrop = { showBgCropDialog = true },
                            onClearBgImage = onClearBackgroundImage,
                            onPickColor = { activeColorTarget = it }
                        )
                    }

                    Spacer(Modifier.height(110.dp))
                }
            }

            val bg = MaterialTheme.colorScheme.background
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to bg,
                            1.0f to Color.Transparent
                        )
                    )
            )
        }
    }

    // Color Picker Modal
    activeColorTarget?.let { target ->
        val initial = when (target) {
            ColorTarget.TEXT -> config.textColor
            ColorTarget.OUTLINE -> config.outlineColor
            ColorTarget.BG_PRIMARY -> config.backgroundColor
            ColorTarget.BG_SECONDARY -> config.secondaryBackgroundColor
            ColorTarget.BORDER_LIGHT -> config.borderLightColor
        }
        ColorPickerDialog(
            initialColor = initial,
            title = strings.colorTargetTitles[target.index],
            onColorSelected = { chosen ->
                val argb = chosen.toArgb()
                onUpdateConfig {
                    when (target) {
                        ColorTarget.TEXT -> it.copy(textColorArgb = argb)
                        ColorTarget.OUTLINE -> it.copy(outlineColorArgb = argb)
                        ColorTarget.BG_PRIMARY -> it.copy(backgroundColorArgb = argb)
                        ColorTarget.BG_SECONDARY -> it.copy(secondaryBackgroundColorArgb = argb)
                        ColorTarget.BORDER_LIGHT -> it.copy(borderLightColorArgb = argb)
                    }
                }
                activeColorTarget = null
            },
            onDismiss = { activeColorTarget = null }
        )
    }

    // Save to Library Dialog
    if (showSaveDialog) {
        var titleInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text(strings.saveDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.saveDialogHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(strings.saveNameLabel) },
                        placeholder = { Text(config.text.ifBlank { strings.unnamedMarquee }) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsNew(titleInput)
                        showSaveDialog = false
                    },
                    shape = CircleShape
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Edge-to-Edge Fade ModalBottomSheet for Emojis & Quick Bar
    if (showSymbolSheet) {
        QuickSymbolsBottomSheet(
            quickSymbols = state.settings.quickSymbols,
            onInsertSymbol = { sym ->
                onUpdateConfig { it.copy(text = it.text + sym) }
            },
            onAddQuickSymbol = onAddQuickSymbol,
            onRemoveQuickSymbol = onRemoveQuickSymbol,
            onResetDefaults = onResetQuickSymbols,
            onDismiss = { showSymbolSheet = false }
        )
    }

    // Interactive Doodle Studio Modal
    if (showDoodleStudio) {
        DoodleEditorDialog(
            config = config,
            customFonts = state.settings.customFonts,
            hapticEnabled = hapticEnabled,
            onSaveStrokes = { strokes, aspect ->
                onUpdateDoodleStrokes(strokes, aspect)
                showDoodleStudio = false
            },
            onDismiss = { showDoodleStudio = false }
        )
    }

    // Background Image Interactive Crop / Zoom / Position Modal
    if (showBgCropDialog && config.backgroundImageFileName != null) {
        BackgroundImageCropDialog(
            config = config,
            customFonts = state.settings.customFonts,
            onApplyCrop = { zoom, offX, offY ->
                onUpdateConfig {
                    it.copy(
                        backgroundImageZoom = zoom,
                        backgroundImageOffsetX = offX,
                        backgroundImageOffsetY = offY
                    )
                }
                showBgCropDialog = false
            },
            onDismiss = { showBgCropDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickSymbolsBottomSheet(
    quickSymbols: List<String>,
    onInsertSymbol: (String) -> Unit,
    onAddQuickSymbol: (String) -> Unit,
    onRemoveQuickSymbol: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetColor = MaterialTheme.colorScheme.surfaceContainerLow

    var customInput by remember { mutableStateOf("") }
    var selectedCategoryIdx by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetColor,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            // Fixed Sheet Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.emojiSheetTitle,
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(onClick = onDismiss) {
                    Text(strings.done)
                }
            }

            // Scrollable body with smooth top & bottom Edge-to-Edge fade gradients
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = customInput,
                        onValueChange = { customInput = it.take(12) },
                        label = { Text(strings.emojiInputLabel) },
                        placeholder = { Text(strings.emojiInputPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                if (customInput.isNotBlank()) {
                                    onInsertSymbol(customInput)
                                    customInput = ""
                                }
                            },
                            enabled = customInput.isNotBlank(),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.insertToText)
                        }
                        Button(
                            onClick = {
                                if (customInput.isNotBlank()) {
                                    onAddQuickSymbol(customInput)
                                    customInput = ""
                                }
                            },
                            enabled = customInput.isNotBlank(),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.addToQuickBar)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.currentQuickBarTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = onResetDefaults) {
                            Text(strings.resetDefaultsShort)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickSymbols.forEach { sym ->
                            InputChip(
                                selected = false,
                                onClick = { onInsertSymbol(sym) },
                                label = { Text(sym) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.delete,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { onRemoveQuickSymbol(sym) }
                                    )
                                },
                                shape = CircleShape
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                    Text(
                        text = strings.commonEmojiTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EmojiCatalog.indices.toList()) { idx ->
                            FilterChip(
                                selected = selectedCategoryIdx == idx,
                                onClick = { selectedCategoryIdx = idx },
                                label = { Text(strings.emojiCategories.getOrElse(idx) { "" }) },
                                shape = CircleShape
                            )
                        }
                    }

                    val activeEmojis = EmojiCatalog[selectedCategoryIdx]
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeEmojis.forEach { emoji ->
                            val inBar = emoji in quickSymbols
                            Surface(
                                shape = CircleShape,
                                color = if (inBar) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onAddQuickSymbol(emoji)
                                        onInsertSymbol(emoji)
                                    }
                            ) {
                                Text(
                                    text = emoji,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                }

                // Top & bottom vertical fade scrims inside the sheet
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to sheetColor,
                                1.0f to Color.Transparent
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                1.0f to sheetColor
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun PreviewMiniPillButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
        } else {
            Color.Black.copy(alpha = 0.52f)
        },
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) MaterialTheme.colorScheme.onPrimary else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentTabControls(
    config: MarqueeConfig,
    quickSymbols: List<String>,
    customFonts: List<CustomFontEntry>,
    hapticEnabled: Boolean,
    onUpdateConfig: ((MarqueeConfig) -> MarqueeConfig) -> Unit,
    onOpenMoreSymbols: () -> Unit,
    onRequestImportFont: () -> Unit,
    onRemoveCustomFont: (String) -> Unit
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current

    ExpressiveSectionCard(title = strings.displayTextSection, icon = Icons.Rounded.TextFields) {
        OutlinedTextField(
            value = config.text,
            onValueChange = { newText -> onUpdateConfig { it.copy(text = newText) } },
            placeholder = { Text(strings.displayTextPlaceholder) },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            trailingIcon = {
                if (config.text.isNotEmpty()) {
                    IconButton(onClick = { onUpdateConfig { it.copy(text = "") } }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.clearText)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(quickSymbols) { symbol ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onUpdateConfig { it.copy(text = it.text + symbol) }
                        }
                ) {
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            item {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onOpenMoreSymbols()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.moreSymbols,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }

    ExpressiveSectionCard(title = strings.fontAndLayoutSection, icon = Icons.Rounded.FontDownload) {
        LabeledSlider(
            title = strings.fontSize,
            value = config.fontSizeSp,
            valueRange = 24f..120f,
            valueLabel = "${config.fontSizeSp.roundToInt()} sp",
            onValueChange = { v -> onUpdateConfig { it.copy(fontSizeSp = v) } }
        )

        LabeledSlider(
            title = strings.letterSpacing,
            value = config.letterSpacingSp,
            valueRange = -2f..16f,
            valueLabel = "${config.letterSpacingSp.roundToInt()} sp",
            onValueChange = { v -> onUpdateConfig { it.copy(letterSpacingSp = v) } }
        )

        Text(
            text = strings.fontStyle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(MarqueeFontId.entries) { font ->
                val selected = config.customFontId == null && config.fontId == font
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onUpdateConfig {
                            it.copy(
                                fontId = font,
                                customFontId = null,
                                fontWeight = font.coerceWeight(it.fontWeight)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = strings.fontLabels[font] ?: font.label,
                            fontFamily = if (font == MarqueeFontId.GOOGLE_SANS) {
                                MaterialTheme.typography.labelLarge.fontFamily
                            } else {
                                font.toFontFamily()
                            }
                        )
                    },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                    shape = CircleShape
                )
            }

            items(customFonts, key = { it.id }) { custom ->
                val selected = config.customFontId == custom.id
                InputChip(
                    selected = selected,
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onUpdateConfig { it.copy(customFontId = custom.id) }
                    },
                    label = { Text(custom.name) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.removeFont,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onRemoveCustomFont(custom.id) }
                        )
                    },
                    shape = CircleShape
                )
            }

            item {
                AssistChip(
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onRequestImportFont()
                    },
                    label = { Text(strings.importTtf) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    shape = CircleShape
                )
            }
        }

        Text(
            text = strings.fontWeight,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (config.customFontId != null) {
            Text(
                text = strings.customFontWeightNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                config.fontId.supportedWeights.forEach { weight ->
                    FilterChip(
                        selected = config.fontWeight == weight,
                        onClick = {
                            if (hapticEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onUpdateConfig { it.copy(fontWeight = weight) }
                        },
                        label = { Text(strings.weightLabels[weight] ?: weight.label) },
                        shape = CircleShape
                    )
                }
            }
            if (config.fontId == MarqueeFontId.GOOGLE_SANS) {
                Text(
                    text = strings.googleSansNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleTabControls(
    config: MarqueeConfig,
    hapticEnabled: Boolean,
    onUpdateConfig: ((MarqueeConfig) -> MarqueeConfig) -> Unit,
    onOpenDoodleStudio: () -> Unit,
    onPickColor: (ColorTarget) -> Unit
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current

    ExpressiveSectionCard(title = strings.textColorSection, icon = Icons.Rounded.Palette) {
        ColorSwatchPicker(
            selectedColor = config.textColor,
            presets = PresetTextColors,
            hapticEnabled = hapticEnabled,
            onSelectColor = { c -> onUpdateConfig { it.copy(textColorArgb = c.toArgb()) } },
            onOpenCustomPicker = { onPickColor(ColorTarget.TEXT) }
        )
    }

    ExpressiveSectionCard(title = strings.textEffectSection, icon = Icons.Rounded.AutoAwesome) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextEffect.entries.forEach { effect ->
                val selected = config.textEffect == effect
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onUpdateConfig { it.copy(textEffect = effect) }
                    },
                    label = { Text(strings.textEffects[effect] ?: effect.label) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                    shape = CircleShape
                )
            }
        }

        if (config.textEffect == TextEffect.OUTLINE) {
            Text(
                text = strings.outlineColor,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ColorSwatchPicker(
                selectedColor = config.outlineColor,
                presets = PresetTextColors,
                hapticEnabled = hapticEnabled,
                onSelectColor = { c -> onUpdateConfig { it.copy(outlineColorArgb = c.toArgb()) } },
                onOpenCustomPicker = { onPickColor(ColorTarget.OUTLINE) }
            )
        }
    }

    ExpressiveSectionCard(title = strings.dotMatrixSection, icon = Icons.Rounded.GridOn) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DotMatrixStyle.entries.forEach { style ->
                val selected = config.dotMatrixStyle == style
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onUpdateConfig { it.copy(dotMatrixStyle = style) }
                    },
                    label = { Text(strings.dotMatrixStyles[style] ?: style.label) },
                    shape = CircleShape
                )
            }
        }

        if (config.dotMatrixStyle != DotMatrixStyle.NONE) {
            LabeledSlider(
                title = strings.dotMatrixDensity,
                value = config.dotMatrixDensity,
                valueRange = 0f..1f,
                valueLabel = "${(config.dotMatrixDensity * 100).roundToInt()}%",
                onValueChange = { v -> onUpdateConfig { it.copy(dotMatrixDensity = v) } }
            )
        }
    }

    // Freehand Doodle Decoration Section
    ExpressiveSectionCard(
        title = strings.doodleSection,
        icon = Icons.Rounded.Brush,
        trailing = {
            Text(
                text = strings.doodleStrokeCount(config.doodleStrokes.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    ) {
        SettingsSwitchRow(
            title = strings.enableDoodle,
            subtitle = strings.enableDoodleSubtitle,
            checked = config.doodleEnabled,
            hapticEnabled = hapticEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(doodleEnabled = enabled) } }
        )
        FilledTonalButton(
            onClick = onOpenDoodleStudio,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.editDoodleButton)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotionTabControls(
    config: MarqueeConfig,
    hapticEnabled: Boolean,
    onUpdateConfig: ((MarqueeConfig) -> MarqueeConfig) -> Unit
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current

    ExpressiveSectionCard(title = strings.scrollAndSpeedSection, icon = Icons.Rounded.Speed) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ScrollMode.entries.forEach { mode ->
                val selected = config.scrollMode == mode
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onUpdateConfig { it.copy(scrollMode = mode) }
                    },
                    label = { Text(strings.scrollModes[mode] ?: mode.label) },
                    leadingIcon = if (selected) {
                        { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                    shape = CircleShape
                )
            }
        }

        if (config.scrollMode != ScrollMode.STATIC) {
            LabeledSlider(
                title = strings.scrollSpeed,
                value = config.speedDpPerSec,
                valueRange = 0f..400f,
                valueLabel = if (config.speedDpPerSec < 1f) {
                    strings.pausedLabel
                } else {
                    "${config.speedDpPerSec.roundToInt()}"
                },
                onValueChange = { v -> onUpdateConfig { it.copy(speedDpPerSec = v) } }
            )
        }
    }

    ExpressiveSectionCard(title = strings.blinkAndFlipSection, icon = Icons.Rounded.AutoAwesome) {
        SettingsSwitchRow(
            title = strings.textBlink,
            subtitle = strings.textBlinkSubtitle,
            checked = config.isBlinking,
            hapticEnabled = hapticEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(isBlinking = enabled) } }
        )

        if (config.isBlinking) {
            LabeledSlider(
                title = strings.blinkFrequency,
                value = config.blinkFrequencyHz,
                valueRange = 0.5f..6f,
                valueLabel = "${"%.1f".format(config.blinkFrequencyHz)} Hz",
                onValueChange = { v -> onUpdateConfig { it.copy(blinkFrequencyHz = v) } }
            )
        }

        SettingsSwitchRow(
            title = strings.horizontalMirror,
            subtitle = strings.horizontalMirrorSubtitle,
            checked = config.isMirrored,
            hapticEnabled = hapticEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(isMirrored = enabled) } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackgroundTabControls(
    config: MarqueeConfig,
    hapticEnabled: Boolean,
    onUpdateConfig: ((MarqueeConfig) -> MarqueeConfig) -> Unit,
    onPickBgImage: () -> Unit,
    onAdjustBgCrop: () -> Unit,
    onClearBgImage: () -> Unit,
    onPickColor: (ColorTarget) -> Unit
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current

    ExpressiveSectionCard(title = strings.backgroundStyleSection, icon = Icons.Rounded.Wallpaper) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BackgroundStyle.entries.forEach { style ->
                val selected = config.backgroundStyle == style
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        if (style == BackgroundStyle.IMAGE && config.backgroundImageFileName == null) {
                            onPickBgImage()
                        } else {
                            onUpdateConfig { it.copy(backgroundStyle = style) }
                        }
                    },
                    label = { Text(strings.backgroundStyles[style] ?: style.label) },
                    shape = CircleShape
                )
            }
        }

        if (config.backgroundStyle == BackgroundStyle.IMAGE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onPickBgImage,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (config.backgroundImageFileName == null) {
                            strings.pickBackgroundImage
                        } else {
                            strings.changeBackgroundImage
                        }
                    )
                }
                if (config.backgroundImageFileName != null) {
                    OutlinedButton(
                        onClick = onClearBgImage,
                        shape = CircleShape
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = strings.clearBackgroundImage,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (config.backgroundImageFileName != null) {
                OutlinedButton(
                    onClick = onAdjustBgCrop,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.adjustBgCrop)
                }

                LabeledSlider(
                    title = strings.bgImageDim,
                    value = config.backgroundImageDim,
                    valueRange = 0f..0.85f,
                    valueLabel = "${(config.backgroundImageDim * 100).roundToInt()}%",
                    onValueChange = { v -> onUpdateConfig { it.copy(backgroundImageDim = v) } }
                )
            }
        } else {
            Text(
                text = strings.primaryBgColor,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ColorSwatchPicker(
                selectedColor = config.backgroundColor,
                presets = PresetBackgroundColors,
                hapticEnabled = hapticEnabled,
                onSelectColor = { c -> onUpdateConfig { it.copy(backgroundColorArgb = c.toArgb()) } },
                onOpenCustomPicker = { onPickColor(ColorTarget.BG_PRIMARY) }
            )

            if (config.backgroundStyle == BackgroundStyle.GRADIENT ||
                config.backgroundStyle == BackgroundStyle.BLINK
            ) {
                Text(
                    text = if (config.backgroundStyle == BackgroundStyle.GRADIENT) {
                        strings.gradientSecondColor
                    } else {
                        strings.blinkTransitionColor
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ColorSwatchPicker(
                    selectedColor = config.secondaryBackgroundColor,
                    presets = PresetBackgroundColors,
                    hapticEnabled = hapticEnabled,
                    onSelectColor = { c -> onUpdateConfig { it.copy(secondaryBackgroundColorArgb = c.toArgb()) } },
                    onOpenCustomPicker = { onPickColor(ColorTarget.BG_SECONDARY) }
                )
            }
        }
    }

    ExpressiveSectionCard(title = strings.borderLightSection, icon = Icons.Rounded.AutoAwesome) {
        SettingsSwitchRow(
            title = strings.enableBorderLight,
            subtitle = strings.enableBorderLightSubtitle,
            checked = config.borderLightEnabled,
            hapticEnabled = hapticEnabled,
            onCheckedChange = { enabled -> onUpdateConfig { it.copy(borderLightEnabled = enabled) } }
        )

        if (config.borderLightEnabled) {
            Text(
                text = strings.borderLightColor,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            ColorSwatchPicker(
                selectedColor = config.borderLightColor,
                presets = PresetTextColors,
                hapticEnabled = hapticEnabled,
                onSelectColor = { c -> onUpdateConfig { it.copy(borderLightColorArgb = c.toArgb()) } },
                onOpenCustomPicker = { onPickColor(ColorTarget.BORDER_LIGHT) }
            )
        }
    }
}
