package com.zjys.marquee.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zjys.marquee.data.MarqueeRepository
import com.zjys.marquee.data.PersistedAppData
import com.zjys.marquee.model.AppDestination
import com.zjys.marquee.model.AppSettings
import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.DefaultQuickSymbols
import com.zjys.marquee.model.DoodleStroke
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.MarqueeTemplate
import com.zjys.marquee.model.MarqueeUiState
import com.zjys.marquee.model.SavedMarquee
import com.zjys.marquee.ui.components.clearBackgroundBitmapCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface MarqueeFeedback {
    data class Message(val text: String) : MarqueeFeedback
    data class DeletedSaved(val item: SavedMarquee, val previousIndex: Int) : MarqueeFeedback
}

@OptIn(FlowPreview::class)
class MarqueeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MarqueeRepository(application)

    private val _uiState: MutableStateFlow<MarqueeUiState>
    val uiState: StateFlow<MarqueeUiState>

    private val _feedback = MutableSharedFlow<MarqueeFeedback>(extraBufferCapacity = 4)
    val feedback: SharedFlow<MarqueeFeedback> = _feedback.asSharedFlow()

    init {
        val initial = repository.load()
        _uiState = MutableStateFlow(
            MarqueeUiState(
                config = initial.config,
                savedList = initial.savedList,
                settings = initial.settings
            )
        )
        uiState = _uiState.asStateFlow()

        viewModelScope.launch {
            _uiState
                .map { PersistedAppData(it.config, it.savedList, it.settings) }
                .distinctUntilChanged()
                .debounce(250L)
                .collect { persisted ->
                    withContext(Dispatchers.IO) {
                        repository.save(persisted)
                    }
                }
        }
    }

    fun updateConfig(transform: (MarqueeConfig) -> MarqueeConfig) {
        _uiState.update { state ->
            val updated = transform(state.config)
            val normalized = if (updated.customFontId == null) {
                updated.copy(fontWeight = updated.fontId.coerceWeight(updated.fontWeight))
            } else {
                updated
            }
            state.copy(config = normalized)
        }
    }

    fun updateDoodleStrokes(strokes: List<DoodleStroke>, aspectRatio: Float) {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    doodleStrokes = strokes,
                    doodleAspectRatio = aspectRatio.coerceIn(0.5f, 4f),
                    doodleEnabled = if (strokes.isNotEmpty()) true else state.config.doodleEnabled
                )
            )
        }
    }

    fun importBackgroundImage(uri: Uri, onImported: () -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.importBackgroundImage(uri)
            }
            result
                .onSuccess { fileName ->
                    _uiState.update { state ->
                        state.copy(
                            config = state.config.copy(
                                backgroundStyle = BackgroundStyle.IMAGE,
                                backgroundImageFileName = fileName,
                                backgroundImageZoom = 1.0f,
                                backgroundImageOffsetX = 0f,
                                backgroundImageOffsetY = 0f
                            )
                        )
                    }
                    onImported()
                }
                .onFailure {
                    _feedback.tryEmit(MarqueeFeedback.Message("讀取背景圖片失敗"))
                }
        }
    }

    fun clearBackgroundImage() {
        _uiState.update { state ->
            state.copy(
                config = state.config.copy(
                    backgroundImageFileName = null,
                    backgroundStyle = if (state.config.backgroundStyle == BackgroundStyle.IMAGE) {
                        BackgroundStyle.SOLID
                    } else {
                        state.config.backgroundStyle
                    }
                )
            )
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            state.copy(settings = transform(state.settings))
        }
    }

    fun toggleShowTemplates() {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(showTemplates = !state.settings.showTemplates))
        }
    }

    fun addQuickSymbol(symbol: String) {
        val cleaned = symbol.trim()
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            if (cleaned in state.settings.quickSymbols) return@update state
            state.copy(
                settings = state.settings.copy(
                    quickSymbols = state.settings.quickSymbols + cleaned
                )
            )
        }
    }

    fun removeQuickSymbol(symbol: String) {
        _uiState.update { state ->
            state.copy(
                settings = state.settings.copy(
                    quickSymbols = state.settings.quickSymbols.filterNot { it == symbol }
                )
            )
        }
    }

    fun resetQuickSymbols() {
        _uiState.update { state ->
            state.copy(settings = state.settings.copy(quickSymbols = DefaultQuickSymbols))
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已恢復預設快捷符號"))
    }

    fun importCustomFont(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.importCustomFont(uri)
            }
            result
                .onSuccess { entry ->
                    _uiState.update { state ->
                        state.copy(
                            settings = state.settings.copy(
                                customFonts = state.settings.customFonts + entry
                            ),
                            config = state.config.copy(customFontId = entry.id)
                        )
                    }
                    _feedback.tryEmit(MarqueeFeedback.Message("已匯入字體「${entry.name}」"))
                }
                .onFailure { err ->
                    _feedback.tryEmit(
                        MarqueeFeedback.Message(err.message ?: "匯入字體失敗，請確認檔案為有效 TTF/OTF")
                    )
                }
        }
    }

    fun removeCustomFont(id: String) {
        val target = _uiState.value.settings.customFonts.firstOrNull { it.id == id } ?: return
        _uiState.update { state ->
            val newConfig = if (state.config.customFontId == id) {
                state.config.copy(customFontId = null)
            } else {
                state.config
            }
            val newSaved = state.savedList.map { saved ->
                if (saved.config.customFontId == id) {
                    saved.copy(config = saved.config.copy(customFontId = null))
                } else {
                    saved
                }
            }
            state.copy(
                config = newConfig,
                savedList = newSaved,
                settings = state.settings.copy(
                    customFonts = state.settings.customFonts.filterNot { it.id == id }
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCustomFontFile(target.fileName)
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已移除自訂字體「${target.name}」"))
    }

    fun navigate(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
    }

    fun togglePreviewPaused() {
        _uiState.update { it.copy(isPreviewPaused = !it.isPreviewPaused) }
    }

    fun enterFullscreen(savedItemIndex: Int? = null) {
        _uiState.update { state ->
            val sorted = state.sortedFilteredSavedList
            if (savedItemIndex != null && savedItemIndex in sorted.indices) {
                state.copy(
                    isFullscreen = true,
                    fullscreenConfigOverride = sorted[savedItemIndex].config,
                    activeFullscreenSavedIndex = savedItemIndex
                )
            } else {
                state.copy(
                    isFullscreen = true,
                    fullscreenConfigOverride = null,
                    activeFullscreenSavedIndex = null
                )
            }
        }
    }

    fun exitFullscreen() {
        _uiState.update {
            it.copy(
                isFullscreen = false,
                fullscreenConfigOverride = null,
                activeFullscreenSavedIndex = null
            )
        }
    }

    fun cycleFullscreenSaved(delta: Int) {
        _uiState.update { state ->
            val list = state.sortedFilteredSavedList
            if (list.isEmpty()) return@update state
            val currentIdx = state.activeFullscreenSavedIndex ?: 0
            val nextIdx = (currentIdx + delta).mod(list.size)
            state.copy(
                fullscreenConfigOverride = list[nextIdx].config,
                activeFullscreenSavedIndex = nextIdx
            )
        }
    }

    fun saveCurrentAsNew(customTitle: String = "") {
        val currentConfig = _uiState.value.config
        val newItem = SavedMarquee(
            id = UUID.randomUUID().toString(),
            title = customTitle.trim(),
            isPinned = false,
            updatedAtMillis = System.currentTimeMillis(),
            config = currentConfig
        )
        _uiState.update { state ->
            state.copy(
                savedList = listOf(newItem) + state.savedList,
                editingSavedId = newItem.id
            )
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已加入收藏"))
    }

    fun overwriteEditingSaved() {
        val state = _uiState.value
        val targetId = state.editingSavedId ?: return saveCurrentAsNew()
        val exists = state.savedList.any { it.id == targetId }
        if (!exists) {
            saveCurrentAsNew()
            return
        }
        _uiState.update { s ->
            s.copy(
                savedList = s.savedList.map { item ->
                    if (item.id == targetId) {
                        item.copy(
                            config = s.config,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    } else {
                        item
                    }
                }
            )
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已更新收藏項目"))
    }

    fun renameSaved(id: String, newTitle: String) {
        _uiState.update { state ->
            state.copy(
                savedList = state.savedList.map {
                    if (it.id == id) it.copy(title = newTitle.trim()) else it
                }
            )
        }
    }

    fun applySavedToEditor(item: SavedMarquee) {
        _uiState.update { state ->
            state.copy(
                config = item.config,
                editingSavedId = item.id,
                currentDestination = AppDestination.MARQUEE,
                isPreviewPaused = false
            )
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已套用「${item.displayTitle}」"))
    }

    fun applyTemplate(template: MarqueeTemplate, localizedText: String) {
        _uiState.update { state ->
            state.copy(
                config = template.config.copy(text = localizedText),
                editingSavedId = null,
                currentDestination = AppDestination.MARQUEE,
                isPreviewPaused = false
            )
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已套用範本"))
    }

    fun togglePin(id: String) {
        _uiState.update { state ->
            state.copy(
                savedList = state.savedList.map {
                    if (it.id == id) it.copy(isPinned = !it.isPinned) else it
                }
            )
        }
    }

    fun reorderSaved(fromId: String, toId: String) {
        if (fromId == toId) return
        _uiState.update { state ->
            val list = state.savedList.toMutableList()
            val fromIdx = list.indexOfFirst { it.id == fromId }
            val toIdx = list.indexOfFirst { it.id == toId }
            if (fromIdx == -1 || toIdx == -1) return@update state
            if (list[fromIdx].isPinned != list[toIdx].isPinned) return@update state
            val moved = list.removeAt(fromIdx)
            list.add(toIdx, moved)
            state.copy(savedList = list)
        }
    }

    fun deleteSaved(id: String) {
        val currentList = _uiState.value.savedList
        val index = currentList.indexOfFirst { it.id == id }
        if (index == -1) return
        val removed = currentList[index]
        _uiState.update { state ->
            state.copy(
                savedList = state.savedList.filterNot { it.id == id },
                editingSavedId = if (state.editingSavedId == id) null else state.editingSavedId
            )
        }
        _feedback.tryEmit(MarqueeFeedback.DeletedSaved(removed, index))
    }

    fun undoDeleteSaved(item: SavedMarquee, previousIndex: Int) {
        _uiState.update { state ->
            if (state.savedList.any { it.id == item.id }) return@update state
            val mutable = state.savedList.toMutableList()
            val insertAt = previousIndex.coerceIn(0, mutable.size)
            mutable.add(insertAt, item)
            state.copy(savedList = mutable)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    suspend fun exportBackupJsonAsync(): String {
        val state = _uiState.value
        return withContext(Dispatchers.IO) {
            repository.exportBackupJson(
                PersistedAppData(state.config, state.savedList, state.settings)
            )
        }
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repository.restoreBackupJson(json)
            }
            result
                .onSuccess { restored ->
                    clearBackgroundBitmapCache()
                    _uiState.update { state ->
                        val existingFonts = state.settings.customFonts
                        state.copy(
                            config = restored.config.copy(
                                customFontId = restored.config.customFontId?.takeIf { id ->
                                    existingFonts.any { it.id == id }
                                }
                            ),
                            savedList = restored.savedList,
                            settings = restored.settings.copy(customFonts = existingFonts),
                            editingSavedId = null
                        )
                    }
                    withContext(Dispatchers.IO) {
                        repository.save(
                            PersistedAppData(
                                config = _uiState.value.config,
                                savedList = _uiState.value.savedList,
                                settings = _uiState.value.settings
                            )
                        )
                    }
                    _feedback.tryEmit(
                        MarqueeFeedback.Message("已匯入備份（共 ${restored.savedList.size} 筆收藏）")
                    )
                }
                .onFailure {
                    _feedback.tryEmit(MarqueeFeedback.Message("備份檔格式錯誤，無法匯入"))
                }
        }
    }

    fun resetToDefaults() {
        val defaults = PersistedAppData()
        _uiState.update { state ->
            state.copy(
                config = defaults.config,
                settings = defaults.settings.copy(customFonts = state.settings.customFonts),
                editingSavedId = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.save(
                PersistedAppData(
                    config = _uiState.value.config,
                    savedList = _uiState.value.savedList,
                    settings = _uiState.value.settings
                )
            )
        }
        _feedback.tryEmit(MarqueeFeedback.Message("已重設所有設定（保留收藏與自訂字體）"))
    }
}
