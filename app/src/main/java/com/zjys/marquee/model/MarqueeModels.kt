package com.zjys.marquee.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class AppLanguage {
    SYSTEM,
    ZH_TW,
    ZH_CN,
    EN,
    JA,
    KO
}

enum class AppDestination(val label: String) {
    MARQUEE("跑馬燈"),
    SAVED("收藏"),
    SETTINGS("設定")
}

enum class ScrollMode(val label: String) {
    RTL("由右至左"),
    LTR("由左至右"),
    BOUNCE("來回彈跳"),
    STATIC("靜止置中")
}

enum class TextEffect(val label: String) {
    NONE("無特效"),
    NEON("霓虹燈效"),
    OUTLINE("文字描邊"),
    RAINBOW("彩虹漸層")
}

enum class DotMatrixStyle(val label: String) {
    NONE("關閉"),
    CIRCLE("圓形點陣"),
    SQUARE("方形點陣")
}

enum class BackgroundStyle(val label: String) {
    SOLID("純色"),
    GRADIENT("漸層"),
    BLINK("閃爍"),
    IMAGE("圖片")
}

enum class DoodleBrushType {
    PEN,
    HIGHLIGHTER
}

@Immutable
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@Immutable
data class DoodleStroke(
    val id: String = UUID.randomUUID().toString(),
    val brushType: DoodleBrushType = DoodleBrushType.PEN,
    val colorArgb: Int = 0xFFFFEB3B.toInt(),
    val widthFraction: Float = 0.025f,
    val points: List<NormalizedPoint> = emptyList()
) {
    val color: Color get() = Color(colorArgb)
}

enum class MarqueeWeight(val label: String, val numericWeight: Int) {
    LIGHT("細", 300),
    NORMAL("正常", 400),
    MEDIUM("適中", 500),
    BOLD("粗體", 700),
    BLACK("特粗", 900)
}

enum class MarqueeFontId(
    val label: String,
    val supportedWeights: List<MarqueeWeight>
) {
    SANS(
        label = "黑體",
        supportedWeights = listOf(
            MarqueeWeight.LIGHT,
            MarqueeWeight.NORMAL,
            MarqueeWeight.MEDIUM,
            MarqueeWeight.BOLD,
            MarqueeWeight.BLACK
        )
    ),
    GOOGLE_SANS(
        label = "Google Sans (英數)",
        supportedWeights = listOf(
            MarqueeWeight.NORMAL,
            MarqueeWeight.MEDIUM,
            MarqueeWeight.BOLD
        )
    ),
    SERIF(
        label = "明體",
        supportedWeights = listOf(
            MarqueeWeight.NORMAL,
            MarqueeWeight.BOLD
        )
    ),
    MONOSPACE(
        label = "等寬體",
        supportedWeights = listOf(
            MarqueeWeight.NORMAL,
            MarqueeWeight.BOLD
        )
    );

    fun coerceWeight(weight: MarqueeWeight): MarqueeWeight {
        if (weight in supportedWeights) return weight
        return supportedWeights.minByOrNull { kotlin.math.abs(it.numericWeight - weight.numericWeight) }
            ?: MarqueeWeight.NORMAL
    }
}

@Immutable
data class CustomFontEntry(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val fileName: String
)

enum class AppThemeMode(val label: String) {
    LIGHT("淺色"),
    DARK("深色"),
    SYSTEM("跟隨系統")
}

enum class FullscreenExitMode(val label: String, val hint: String) {
    DOUBLE_TAP("雙擊退出", "雙擊螢幕退出，輕點顯示快捷工具"),
    LONG_PRESS("長按退出", "長按螢幕退出，輕點顯示快捷工具"),
    LOCK_BUTTON("按鈕解鎖", "僅透過鎖定/退出鍵離開，完全防誤觸"),
    SINGLE_TAP("單擊退出", "輕點螢幕任意處立即退出")
}

enum class FullscreenOrientation(val label: String) {
    LANDSCAPE("橫向鎖定"),
    PORTRAIT("直向鎖定"),
    AUTO("跟隨旋轉")
}

enum class ThemePalettePreset(val label: String, val seedArgb: Int) {
    VIOLET("暮光紫", 0xFF6750A4.toInt()),
    OCEAN("深海藍", 0xFF0061A4.toInt()),
    EMERALD("森之綠", 0xFF006D3B.toInt()),
    CRIMSON("暮紅", 0xFFBA1A1A.toInt()),
    AMBER("琥珀金", 0xFF8B5000.toInt()),
    CYAN("賽博青", 0xFF006874.toInt()),
    CUSTOM("自訂色", 0xFF6750A4.toInt())
}

@Immutable
data class MarqueeConfig(
    val text: String = "在此輸入文字",
    val fontSizeSp: Float = 56f,
    val fontId: MarqueeFontId = MarqueeFontId.SANS,
    val customFontId: String? = null,
    val fontWeight: MarqueeWeight = MarqueeWeight.BOLD,
    val letterSpacingSp: Float = 0f,
    val textColorArgb: Int = 0xFFFFFFFF.toInt(),
    val outlineColorArgb: Int = 0xFF00E5FF.toInt(),
    val backgroundColorArgb: Int = 0xFF000000.toInt(),
    val secondaryBackgroundColorArgb: Int = 0xFF1A0033.toInt(),
    val backgroundStyle: BackgroundStyle = BackgroundStyle.SOLID,
    val backgroundImageFileName: String? = null,
    val backgroundImageDim: Float = 0.35f,
    val backgroundImageZoom: Float = 1.0f,
    val backgroundImageOffsetX: Float = 0f,
    val backgroundImageOffsetY: Float = 0f,
    val speedDpPerSec: Float = 140f,
    val scrollMode: ScrollMode = ScrollMode.RTL,
    val isBlinking: Boolean = false,
    val blinkFrequencyHz: Float = 1.6f,
    val textEffect: TextEffect = TextEffect.NONE,
    val dotMatrixStyle: DotMatrixStyle = DotMatrixStyle.NONE,
    val dotMatrixDensity: Float = 0.5f,
    val borderLightEnabled: Boolean = false,
    val borderLightColorArgb: Int = 0xFF00E5FF.toInt(),
    val isMirrored: Boolean = false,
    val doodleEnabled: Boolean = false,
    val doodleAspectRatio: Float = 2.0f,
    val doodleStrokes: List<DoodleStroke> = emptyList()
) {
    val textColor: Color get() = Color(textColorArgb)
    val outlineColor: Color get() = Color(outlineColorArgb)
    val backgroundColor: Color get() = Color(backgroundColorArgb)
    val secondaryBackgroundColor: Color get() = Color(secondaryBackgroundColorArgb)
    val borderLightColor: Color get() = Color(borderLightColorArgb)
}

@Immutable
data class SavedMarquee(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val isPinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val config: MarqueeConfig
) {
    val displayTitle: String
        get() = title.ifBlank { config.text.ifBlank { "未命名跑馬燈" } }
}

@Immutable
data class MarqueeTemplate(
    val id: String,
    val name: String,
    val config: MarqueeConfig
)

@Immutable
data class AppSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val useDynamicColors: Boolean = true,
    val themePreset: ThemePalettePreset = ThemePalettePreset.VIOLET,
    val customThemeColorArgb: Int = 0xFF6750A4.toInt(),
    val hapticEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val autoMaxBrightness: Boolean = true,
    val fullscreenExitMode: FullscreenExitMode = FullscreenExitMode.DOUBLE_TAP,
    val fullscreenOrientation: FullscreenOrientation = FullscreenOrientation.LANDSCAPE,
    val showDeleteConfirmation: Boolean = true,
    val showTemplates: Boolean = true,
    val quickSymbols: List<String> = DefaultQuickSymbols,
    val customFonts: List<CustomFontEntry> = emptyList()
) {
    val activeSeedColor: Color
        get() = if (themePreset == ThemePalettePreset.CUSTOM) {
            Color(customThemeColorArgb)
        } else {
            Color(themePreset.seedArgb)
        }
}

@Immutable
data class MarqueeUiState(
    val config: MarqueeConfig = MarqueeConfig(),
    val editingSavedId: String? = null,
    val savedList: List<SavedMarquee> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val currentDestination: AppDestination = AppDestination.MARQUEE,
    val isFullscreen: Boolean = false,
    val fullscreenConfigOverride: MarqueeConfig? = null,
    val activeFullscreenSavedIndex: Int? = null,
    val searchQuery: String = "",
    val isPreviewPaused: Boolean = false
) {
    val activeFullscreenConfig: MarqueeConfig
        get() = fullscreenConfigOverride ?: config

    val sortedFilteredSavedList: List<SavedMarquee>
        get() {
            val query = searchQuery.trim()
            val filtered = if (query.isEmpty()) {
                savedList
            } else {
                savedList.filter {
                    it.displayTitle.contains(query, ignoreCase = true) ||
                        it.config.text.contains(query, ignoreCase = true)
                }
            }
            return filtered.sortedByDescending { it.isPinned }
        }
}

val PresetTextColors: List<Color> = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFFFEB3B),
    Color(0xFFFF9800),
    Color(0xFFFF4081),
    Color(0xFFFF1744),
    Color(0xFFE040FB),
    Color(0xFF00E5FF),
    Color(0xFF2979FF),
    Color(0xFF00E676),
    Color(0xFFC6FF00),
    Color(0xFFBDBDBD),
    Color(0xFF000000)
)

val PresetBackgroundColors: List<Color> = listOf(
    Color(0xFF000000),
    Color(0xFF0D1117),
    Color(0xFF1A0033),
    Color(0xFF001B2E),
    Color(0xFF1F0010),
    Color(0xFF002419),
    Color(0xFF261200),
    Color(0xFF1E1E2E),
    Color(0xFF311B92),
    Color(0xFF880E4F),
    Color(0xFF004D40),
    Color(0xFFFFFFFF)
)

val DefaultQuickSymbols: List<String> = listOf(
    "✨", "🔥", "❤️", "🎤", "🎵", "⚡", "✈️", "🎉", "⭐", "🤫", "👏", "💯"
)

val EmojiCatalog: List<List<String>> = listOf(
    listOf("✨", "🔥", "❤️", "💯", "🎉", "⭐", "⚡", "👑", "💎", "🌈", "💥", "💫"),
    listOf("❤️", "🩷", "🧡", "💛", "💚", "🩵", "💙", "💜", "🤍", "💖", "💘", "💝"),
    listOf("🎤", "🎵", "🎶", "🎸", "🥁", "🎹", "🎧", "🎺", "🎻", "🪩", "🎊", "🥳"),
    listOf("👏", "🙌", "🫶", "👍", "✌️", "🤘", "🤙", "👋", "🙏", "💪", "👌", "🫰"),
    listOf("😍", "🥰", "🤩", "😎", "🥹", "😭", "😂", "🤫", "🫡", "🤗", "🫶", "🔥"),
    listOf("✈️", "🚕", "🚗", "📍", "⏰", "☕", "🍻", "🎂", "🎁", "📸", "⚽", "🏀")
)

const val GITHUB_REPO_URL = "https://github.com/Jimchang3481/MarqueeApp"
