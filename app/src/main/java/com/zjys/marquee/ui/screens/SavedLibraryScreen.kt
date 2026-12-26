package com.zjys.marquee.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.zjys.marquee.data.BuiltInTemplates
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.DotMatrixStyle
import com.zjys.marquee.model.MarqueeTemplate
import com.zjys.marquee.model.MarqueeUiState
import com.zjys.marquee.model.SavedMarquee
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.model.TextEffect
import com.zjys.marquee.ui.components.CornerRadiiPx
import com.zjys.marquee.ui.components.MarqueeCanvas
import com.zjys.marquee.ui.components.rememberDeviceBannerAspectRatio
import com.zjys.marquee.ui.i18n.LocalStrings
import kotlin.math.roundToInt

@Composable
fun SavedLibraryScreen(
    state: MarqueeUiState,
    onSearchChange: (String) -> Unit,
    onToggleShowTemplates: () -> Unit,
    onApplyTemplate: (MarqueeTemplate, String) -> Unit,
    onApplySaved: (SavedMarquee) -> Unit,
    onPlaySavedDirect: (Int) -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameSaved: (String, String) -> Unit,
    onReorderSaved: (String, String) -> Unit,
    onDeleteSaved: (String) -> Unit
) {
    val strings = LocalStrings.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val deviceAspect = rememberDeviceBannerAspectRatio()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val displayedSaved = state.sortedFilteredSavedList
    val latestDisplayed by rememberUpdatedState(displayedSaved)

    var pendingDelete by remember { mutableStateOf<SavedMarquee?>(null) }
    var renamingItem by remember { mutableStateOf<SavedMarquee?>(null) }

    // Default expanded state + per-card override map so both global expand/collapse and individual toggle work cleanly
    var defaultPreviewExpanded by remember { mutableStateOf(true) }
    val cardExpandedOverrides = remember { mutableStateMapOf<String, Boolean>() }

    fun isPreviewExpanded(id: String): Boolean = cardExpandedOverrides[id] ?: defaultPreviewExpanded

    val anyPreviewExpanded = displayedSaved.any { isPreviewExpanded(it.id) }

    // Long-press drag-to-reorder state
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = statusTop + 14.dp,
            bottom = navBottom + 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = strings.savedLibraryTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = strings.savedLibrarySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Built-in Templates Section with Hide/Show Toggle
        item(key = "templates") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.templatesHeader,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(
                        onClick = onToggleShowTemplates,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (state.settings.showTemplates) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Visibility
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (state.settings.showTemplates) {
                                strings.hideTemplates
                            } else {
                                strings.showTemplates
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                AnimatedVisibility(
                    visible = state.settings.showTemplates,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(BuiltInTemplates.all, key = { it.id }) { template ->
                            val localizedText =
                                strings.templateTexts[template.id] ?: template.config.text
                            TemplatePreviewCard(
                                template = template,
                                title = strings.templateNames[template.id] ?: template.name,
                                localizedText = localizedText,
                                deviceAspect = deviceAspect,
                                onClick = { onApplyTemplate(template, localizedText) }
                            )
                        }
                    }
                }
            }
        }

        // Saved Library Header, Expand/Collapse All, & Search
        item(key = "saved_header") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.mySavedCount(state.savedList.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (state.savedList.size > 1 && state.searchQuery.isBlank()) {
                            Text(
                                text = strings.dragToReorderHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (displayedSaved.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val nextExpand = !anyPreviewExpanded
                                defaultPreviewExpanded = nextExpand
                                cardExpandedOverrides.clear()
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (anyPreviewExpanded) {
                                    Icons.Rounded.UnfoldLess
                                } else {
                                    Icons.Rounded.UnfoldMore
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (anyPreviewExpanded) {
                                    strings.collapseAllPreviews
                                } else {
                                    strings.expandAllPreviews
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                if (state.savedList.isNotEmpty()) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchChange,
                        placeholder = { Text(strings.searchSavedPlaceholder) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = strings.clearText)
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Empty State or Draggable Collapsible Saved List
        if (displayedSaved.isEmpty()) {
            item(key = "empty") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (state.searchQuery.isBlank()) strings.emptySavedTitle else strings.emptySearchTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.searchQuery.isBlank()) strings.emptySavedHint else strings.emptySearchHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(displayedSaved, key = { _, item -> item.id }) { index, item ->
                val isDragging = draggingId == item.id
                val canDrag = state.searchQuery.isBlank() && displayedSaved.size > 1
                val previewExpanded = isPreviewExpanded(item.id)
                val animatedScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.03f else 1f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "DragCardScale"
                )
                val animatedElevation by animateDpAsState(
                    targetValue = if (isDragging) 14.dp else 0.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "DragCardElevation"
                )

                SavedMarqueeCard(
                    item = item,
                    customFonts = state.settings.customFonts,
                    deviceAspect = deviceAspect,
                    previewExpanded = previewExpanded,
                    isDragging = isDragging,
                    elevation = animatedElevation,
                    showDragHandle = canDrag,
                    onTogglePreview = {
                        cardExpandedOverrides[item.id] = !previewExpanded
                    },
                    onPlayDirect = { onPlaySavedDirect(index) },
                    onApply = { onApplySaved(item) },
                    onTogglePin = { onTogglePin(item.id) },
                    onRename = { renamingItem = item },
                    onDelete = {
                        if (state.settings.showDeleteConfirmation) {
                            pendingDelete = item
                        } else {
                            onDeleteSaved(item.id)
                        }
                    },
                    modifier = Modifier
                        .then(
                            if (!isDragging) {
                                Modifier.animateItem(
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 16.dp)
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = animatedScale
                            scaleY = animatedScale
                        }
                        .then(
                            if (canDrag) {
                                Modifier.pointerInput(item.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingId = item.id
                                            dragOffsetY = 0f
                                            if (state.settings.hapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffsetY += dragAmount.y

                                            val visibleItems = listState.layoutInfo.visibleItemsInfo
                                            val draggedInfo =
                                                visibleItems.firstOrNull { it.key == item.id }
                                                    ?: return@detectDragGesturesAfterLongPress
                                            val draggedCenter =
                                                draggedInfo.offset + draggedInfo.size / 2f + dragOffsetY

                                            val currentList = latestDisplayed
                                            val currentIdx =
                                                currentList.indexOfFirst { it.id == item.id }
                                            if (currentIdx == -1) return@detectDragGesturesAfterLongPress

                                            if (currentIdx < currentList.lastIndex) {
                                                val nextItem = currentList[currentIdx + 1]
                                                if (nextItem.isPinned == item.isPinned) {
                                                    val nextInfo =
                                                        visibleItems.firstOrNull { it.key == nextItem.id }
                                                    if (nextInfo != null &&
                                                        draggedCenter > nextInfo.offset + nextInfo.size / 2f
                                                    ) {
                                                        onReorderSaved(item.id, nextItem.id)
                                                        dragOffsetY -= (nextInfo.offset - draggedInfo.offset)
                                                        if (state.settings.hapticEnabled) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }
                                            }

                                            if (currentIdx > 0) {
                                                val prevItem = currentList[currentIdx - 1]
                                                if (prevItem.isPinned == item.isPinned) {
                                                    val prevInfo =
                                                        visibleItems.firstOrNull { it.key == prevItem.id }
                                                    if (prevInfo != null &&
                                                        draggedCenter < prevInfo.offset + prevInfo.size / 2f
                                                    ) {
                                                        onReorderSaved(item.id, prevItem.id)
                                                        dragOffsetY += (draggedInfo.offset - prevInfo.offset)
                                                        if (state.settings.hapticEnabled) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                            dragOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragOffsetY = 0f
                                        }
                                    )
                                }
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmMessage(target.displayTitle)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSaved(target.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    shape = CircleShape
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    renamingItem?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renamingItem = null },
            shape = RoundedCornerShape(28.dp),
            title = { Text(strings.renameTitle) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(strings.renameLabel) },
                    placeholder = { Text(target.config.text) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameSaved(target.id, text)
                        renamingItem = null
                    },
                    shape = CircleShape
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingItem = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun TemplatePreviewCard(
    template: MarqueeTemplate,
    title: String,
    localizedText: String,
    deviceAspect: Float,
    onClick: () -> Unit
) {
    val cornerPx = with(LocalDensity.current) { 16.dp.toPx() }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(196.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column {
            MarqueeCanvas(
                config = template.config.copy(
                    text = localizedText,
                    scrollMode = ScrollMode.STATIC
                ),
                fontScaleMultiplier = 0.42f,
                animate = false,
                cornerRadiiPx = CornerRadiiPx.uniform(cornerPx),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .aspectRatio(deviceAspect)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun SavedMarqueeCard(
    item: SavedMarquee,
    customFonts: List<CustomFontEntry>,
    deviceAspect: Float,
    previewExpanded: Boolean,
    isDragging: Boolean,
    elevation: Dp,
    showDragHandle: Boolean,
    onTogglePreview: () -> Unit,
    onPlayDirect: () -> Unit,
    onApply: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val cfg = item.config
    val summary = buildList {
        add(strings.scrollModes[cfg.scrollMode] ?: cfg.scrollMode.label)
        add(strings.speedSummary(cfg.speedDpPerSec.roundToInt()))
        if (cfg.textEffect != TextEffect.NONE) {
            add(strings.textEffects[cfg.textEffect] ?: cfg.textEffect.label)
        }
        if (cfg.dotMatrixStyle != DotMatrixStyle.NONE) {
            add(strings.dotMatrixStyles[cfg.dotMatrixStyle] ?: cfg.dotMatrixStyle.label)
        }
        if (cfg.isBlinking) add(strings.blinkSummary)
        if (cfg.doodleEnabled && cfg.doodleStrokes.isNotEmpty()) add(strings.doodleSummary)
    }.joinToString(" · ")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shadowElevation = elevation,
        border = BorderStroke(
            width = if (isDragging || item.isPinned) 1.6.dp else 1.dp,
            color = when {
                isDragging -> MaterialTheme.colorScheme.primary
                item.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onApply)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Collapsible preview matching exact screen & editor aspect ratio
            AnimatedVisibility(
                visible = previewExpanded,
                enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut() + shrinkVertically(spring(stiffness = Spring.StiffnessMediumLow))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(deviceAspect)
                        .heightIn(min = 120.dp, max = 190.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    val cornerPx = with(LocalDensity.current) { 18.dp.toPx() }
                    MarqueeCanvas(
                        config = cfg.copy(scrollMode = ScrollMode.STATIC),
                        customFonts = customFonts,
                        fontScaleMultiplier = 0.78f,
                        animate = false,
                        cornerRadiiPx = CornerRadiiPx.uniform(cornerPx),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (item.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = strings.pinItem,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = item.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                FilledTonalIconButton(onClick = onPlayDirect) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = strings.directPlay)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showDragHandle) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = strings.dragToReorderHint,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(18.dp)
                        )
                    }
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (item.isPinned) strings.unpinItem else strings.pinItem,
                            tint = if (item.isPinned) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onRename, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.renameTitle,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onTogglePreview, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (previewExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = strings.togglePreview,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}
