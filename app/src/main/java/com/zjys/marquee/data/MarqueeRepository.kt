package com.zjys.marquee.data

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.zjys.marquee.model.AppLanguage
import com.zjys.marquee.model.AppSettings
import com.zjys.marquee.model.AppThemeMode
import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.DefaultQuickSymbols
import com.zjys.marquee.model.DoodleBrushType
import com.zjys.marquee.model.DoodleStroke
import com.zjys.marquee.model.DotMatrixStyle
import com.zjys.marquee.model.FullscreenExitMode
import com.zjys.marquee.model.FullscreenOrientation
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.MarqueeFontId
import com.zjys.marquee.model.MarqueeWeight
import com.zjys.marquee.model.NormalizedPoint
import com.zjys.marquee.model.SavedMarquee
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.model.TextEffect
import com.zjys.marquee.model.ThemePalettePreset
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Base64
import java.util.UUID
import kotlin.math.max

data class PersistedAppData(
    val config: MarqueeConfig = MarqueeConfig(),
    val savedList: List<SavedMarquee> = emptyList(),
    val settings: AppSettings = AppSettings()
)

data class DecodedBackup(
    val data: PersistedAppData,
    val embeddedImages: Map<String, ByteArray> = emptyMap()
)

object MarqueeJsonCodec {
    private const val BACKUP_SCHEMA_VERSION = 2

    private val legacyFontSizes = listOf(24f, 36f, 48f, 64f, 80f)
    private val legacySpeeds = listOf(30f, 60f, 100f, 150f, 250f)
    private val legacyBlinkHz = listOf(0.5f, 0.7f, 1.0f, 1.7f, 3.3f)

    fun encodeStroke(stroke: DoodleStroke): JSONObject = JSONObject().apply {
        put("id", stroke.id)
        put("brushType", stroke.brushType.name)
        put("colorArgb", stroke.colorArgb)
        put("widthFraction", stroke.widthFraction.toDouble())
        val pts = JSONArray()
        stroke.points.forEach { p ->
            pts.put(p.x.toDouble())
            pts.put(p.y.toDouble())
        }
        put("pts", pts)
    }

    fun decodeStroke(obj: JSONObject): DoodleStroke? {
        val ptsArr = obj.optJSONArray("pts") ?: return null
        val points = buildList {
            var i = 0
            while (i + 1 < ptsArr.length()) {
                val x = ptsArr.optDouble(i, 0.0).toFloat()
                val y = ptsArr.optDouble(i + 1, 0.0).toFloat()
                add(NormalizedPoint(x, y))
                i += 2
            }
        }
        if (points.isEmpty()) return null
        return DoodleStroke(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            brushType = enumOrDefault(obj.optString("brushType"), DoodleBrushType.PEN),
            colorArgb = obj.optInt("colorArgb", 0xFFFFEB3B.toInt()),
            widthFraction = obj.optDouble("widthFraction", 0.025).toFloat().coerceIn(0.005f, 0.15f),
            points = points
        )
    }

    fun encodeConfig(config: MarqueeConfig): JSONObject = JSONObject().apply {
        put("text", config.text)
        put("fontSizeSp", config.fontSizeSp.toDouble())
        put("fontId", config.fontId.name)
        if (config.customFontId != null) {
            put("customFontId", config.customFontId)
        }
        put("fontWeight", config.fontWeight.name)
        put("letterSpacingSp", config.letterSpacingSp.toDouble())
        put("textColorArgb", config.textColorArgb)
        put("outlineColorArgb", config.outlineColorArgb)
        put("backgroundColorArgb", config.backgroundColorArgb)
        put("secondaryBackgroundColorArgb", config.secondaryBackgroundColorArgb)
        put("backgroundStyle", config.backgroundStyle.name)
        if (config.backgroundImageFileName != null) {
            put("backgroundImageFileName", config.backgroundImageFileName)
        }
        put("backgroundImageDim", config.backgroundImageDim.toDouble())
        put("backgroundImageZoom", config.backgroundImageZoom.toDouble())
        put("backgroundImageOffsetX", config.backgroundImageOffsetX.toDouble())
        put("backgroundImageOffsetY", config.backgroundImageOffsetY.toDouble())
        put("speedDpPerSec", config.speedDpPerSec.toDouble())
        put("scrollMode", config.scrollMode.name)
        put("isBlinking", config.isBlinking)
        put("blinkFrequencyHz", config.blinkFrequencyHz.toDouble())
        put("textEffect", config.textEffect.name)
        put("dotMatrixStyle", config.dotMatrixStyle.name)
        put("dotMatrixDensity", config.dotMatrixDensity.toDouble())
        put("borderLightEnabled", config.borderLightEnabled)
        put("borderLightColorArgb", config.borderLightColorArgb)
        put("isMirrored", config.isMirrored)
        put("doodleEnabled", config.doodleEnabled)
        put("doodleAspectRatio", config.doodleAspectRatio.toDouble())
        if (config.doodleStrokes.isNotEmpty()) {
            val strokesArr = JSONArray()
            config.doodleStrokes.forEach { strokesArr.put(encodeStroke(it)) }
            put("doodleStrokes", strokesArr)
        }
    }

    fun decodeConfig(obj: JSONObject): MarqueeConfig {
        val default = MarqueeConfig()
        val fontId = enumOrDefault(obj.optString("fontId"), default.fontId)
        val rawWeight = enumOrDefault(obj.optString("fontWeight"), default.fontWeight)
        val customFontId = obj.optString("customFontId", "").ifBlank { null }
        val bgImage = obj.optString("backgroundImageFileName", "").ifBlank { null }
        val strokesArr = obj.optJSONArray("doodleStrokes")
        val strokes = if (strokesArr != null) {
            buildList {
                for (i in 0 until strokesArr.length()) {
                    val sObj = strokesArr.optJSONObject(i) ?: continue
                    decodeStroke(sObj)?.let(::add)
                }
            }
        } else {
            emptyList()
        }

        return MarqueeConfig(
            text = obj.optString("text", default.text),
            fontSizeSp = obj.optDouble("fontSizeSp", default.fontSizeSp.toDouble()).toFloat().coerceIn(24f, 120f),
            fontId = fontId,
            customFontId = customFontId,
            fontWeight = if (customFontId == null) fontId.coerceWeight(rawWeight) else rawWeight,
            letterSpacingSp = obj.optDouble("letterSpacingSp", default.letterSpacingSp.toDouble()).toFloat().coerceIn(-2f, 16f),
            textColorArgb = obj.optInt("textColorArgb", default.textColorArgb),
            outlineColorArgb = obj.optInt("outlineColorArgb", default.outlineColorArgb),
            backgroundColorArgb = obj.optInt("backgroundColorArgb", default.backgroundColorArgb),
            secondaryBackgroundColorArgb = obj.optInt("secondaryBackgroundColorArgb", default.secondaryBackgroundColorArgb),
            backgroundStyle = enumOrDefault(obj.optString("backgroundStyle"), default.backgroundStyle),
            backgroundImageFileName = bgImage,
            backgroundImageDim = obj.optDouble("backgroundImageDim", default.backgroundImageDim.toDouble()).toFloat().coerceIn(0f, 0.85f),
            backgroundImageZoom = obj.optDouble("backgroundImageZoom", default.backgroundImageZoom.toDouble()).toFloat().coerceIn(1f, 4f),
            backgroundImageOffsetX = obj.optDouble("backgroundImageOffsetX", default.backgroundImageOffsetX.toDouble()).toFloat().coerceIn(-1f, 1f),
            backgroundImageOffsetY = obj.optDouble("backgroundImageOffsetY", default.backgroundImageOffsetY.toDouble()).toFloat().coerceIn(-1f, 1f),
            speedDpPerSec = obj.optDouble("speedDpPerSec", default.speedDpPerSec.toDouble()).toFloat().coerceIn(0f, 400f),
            scrollMode = enumOrDefault(obj.optString("scrollMode"), default.scrollMode),
            isBlinking = obj.optBoolean("isBlinking", default.isBlinking),
            blinkFrequencyHz = obj.optDouble("blinkFrequencyHz", default.blinkFrequencyHz.toDouble()).toFloat().coerceIn(0.5f, 8f),
            textEffect = enumOrDefault(obj.optString("textEffect"), default.textEffect),
            dotMatrixStyle = enumOrDefault(obj.optString("dotMatrixStyle"), default.dotMatrixStyle),
            dotMatrixDensity = obj.optDouble("dotMatrixDensity", default.dotMatrixDensity.toDouble()).toFloat().coerceIn(0f, 1f),
            borderLightEnabled = obj.optBoolean("borderLightEnabled", default.borderLightEnabled),
            borderLightColorArgb = obj.optInt("borderLightColorArgb", default.borderLightColorArgb),
            isMirrored = obj.optBoolean("isMirrored", default.isMirrored),
            doodleEnabled = obj.optBoolean("doodleEnabled", default.doodleEnabled),
            doodleAspectRatio = obj.optDouble("doodleAspectRatio", default.doodleAspectRatio.toDouble()).toFloat().coerceIn(0.5f, 4f),
            doodleStrokes = strokes
        )
    }

    fun encodeSavedItem(item: SavedMarquee): JSONObject = JSONObject().apply {
        put("id", item.id)
        put("title", item.title)
        put("isPinned", item.isPinned)
        put("updatedAtMillis", item.updatedAtMillis)
        put("config", encodeConfig(item.config))
    }

    fun decodeSavedItem(obj: JSONObject): SavedMarquee {
        return if (obj.has("config")) {
            SavedMarquee(
                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                title = obj.optString("title", ""),
                isPinned = obj.optBoolean("isPinned", false),
                updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis()),
                config = decodeConfig(obj.getJSONObject("config"))
            )
        } else {
            SavedMarquee(
                id = UUID.randomUUID().toString(),
                title = "",
                isPinned = false,
                updatedAtMillis = System.currentTimeMillis(),
                config = decodeLegacyV1Item(obj)
            )
        }
    }

    fun decodeLegacyV1Item(obj: JSONObject): MarqueeConfig {
        val sizeLevel = obj.optInt("size", 2).coerceIn(0, legacyFontSizes.lastIndex)
        val weightIndex = obj.optInt("weight", 0)
        val speedLevel = obj.optInt("speed", 2).coerceIn(0, legacySpeeds.lastIndex)
        val dirName = obj.optString("dir", "RTL")
        val blinkLevel = obj.optInt("blinkSpeed", 2).coerceIn(0, legacyBlinkHz.lastIndex)
        return MarqueeConfig(
            text = obj.optString("text", "在此輸入文字"),
            fontSizeSp = legacyFontSizes[sizeLevel],
            fontId = MarqueeFontId.SANS,
            fontWeight = if (weightIndex == 1) MarqueeWeight.BOLD else MarqueeWeight.NORMAL,
            textColorArgb = obj.optInt("color", 0xFFFFFFFF.toInt()),
            speedDpPerSec = legacySpeeds[speedLevel],
            scrollMode = if (dirName == "LTR") ScrollMode.LTR else ScrollMode.RTL,
            isBlinking = obj.optBoolean("blink", false),
            blinkFrequencyHz = legacyBlinkHz[blinkLevel]
        )
    }

    fun encodeSettings(settings: AppSettings): JSONObject = JSONObject().apply {
        put("language", settings.language.name)
        put("themeMode", settings.themeMode.name)
        put("amoledBlack", settings.amoledBlack)
        put("useDynamicColors", settings.useDynamicColors)
        put("themePreset", settings.themePreset.name)
        put("customThemeColorArgb", settings.customThemeColorArgb)
        put("hapticEnabled", settings.hapticEnabled)
        put("keepScreenOn", settings.keepScreenOn)
        put("autoMaxBrightness", settings.autoMaxBrightness)
        put("fullscreenExitMode", settings.fullscreenExitMode.name)
        put("fullscreenOrientation", settings.fullscreenOrientation.name)
        put("showDeleteConfirmation", settings.showDeleteConfirmation)
        put("showTemplates", settings.showTemplates)

        val symbolsArr = JSONArray()
        settings.quickSymbols.forEach { symbolsArr.put(it) }
        put("quickSymbols", symbolsArr)

        val fontsArr = JSONArray()
        settings.customFonts.forEach { entry ->
            fontsArr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("name", entry.name)
                    put("fileName", entry.fileName)
                }
            )
        }
        put("customFonts", fontsArr)
    }

    fun decodeSettings(obj: JSONObject): AppSettings {
        val default = AppSettings()
        val symbolsArr = obj.optJSONArray("quickSymbols")
        val quickSymbols = if (symbolsArr != null) {
            buildList {
                for (i in 0 until symbolsArr.length()) {
                    val s = symbolsArr.optString(i, "")
                    if (s.isNotEmpty()) add(s)
                }
            }.ifEmpty { DefaultQuickSymbols }
        } else {
            DefaultQuickSymbols
        }

        val fontsArr = obj.optJSONArray("customFonts")
        val customFonts = if (fontsArr != null) {
            buildList {
                for (i in 0 until fontsArr.length()) {
                    val f = fontsArr.optJSONObject(i) ?: continue
                    val id = f.optString("id", "")
                    val name = f.optString("name", "")
                    val fileName = f.optString("fileName", "")
                    if (id.isNotBlank() && name.isNotBlank() && fileName.isNotBlank()) {
                        add(CustomFontEntry(id = id, name = name, fileName = fileName))
                    }
                }
            }
        } else {
            emptyList()
        }

        return AppSettings(
            language = enumOrDefault(obj.optString("language"), default.language),
            themeMode = enumOrDefault(obj.optString("themeMode"), default.themeMode),
            amoledBlack = obj.optBoolean("amoledBlack", default.amoledBlack),
            useDynamicColors = obj.optBoolean("useDynamicColors", default.useDynamicColors),
            themePreset = enumOrDefault(obj.optString("themePreset"), default.themePreset),
            customThemeColorArgb = obj.optInt("customThemeColorArgb", default.customThemeColorArgb),
            hapticEnabled = obj.optBoolean("hapticEnabled", default.hapticEnabled),
            keepScreenOn = obj.optBoolean("keepScreenOn", default.keepScreenOn),
            autoMaxBrightness = obj.optBoolean("autoMaxBrightness", default.autoMaxBrightness),
            fullscreenExitMode = enumOrDefault(obj.optString("fullscreenExitMode"), default.fullscreenExitMode),
            fullscreenOrientation = enumOrDefault(obj.optString("fullscreenOrientation"), default.fullscreenOrientation),
            showDeleteConfirmation = obj.optBoolean("showDeleteConfirmation", default.showDeleteConfirmation),
            showTemplates = obj.optBoolean("showTemplates", default.showTemplates),
            quickSymbols = quickSymbols,
            customFonts = customFonts
        )
    }

    fun encodeBackup(
        data: PersistedAppData,
        embeddedImages: Map<String, ByteArray> = emptyMap()
    ): String {
        val root = JSONObject().apply {
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("config", encodeConfig(data.config))
            put("settings", encodeSettings(data.settings))
            val items = JSONArray()
            data.savedList.forEach { items.put(encodeSavedItem(it)) }
            put("savedList", items)
            if (embeddedImages.isNotEmpty()) {
                val imagesObj = JSONObject()
                val encoder = Base64.getEncoder()
                embeddedImages.forEach { (fileName, bytes) ->
                    if (bytes.isNotEmpty()) {
                        imagesObj.put(fileName, encoder.encodeToString(bytes))
                    }
                }
                put("backgroundImages", imagesObj)
            }
        }
        return root.toString(2)
    }

    fun decodeBackupWithImages(json: String): Result<DecodedBackup> = runCatching {
        val root = JSONObject(json)
        val config = root.optJSONObject("config")?.let(::decodeConfig) ?: MarqueeConfig()
        val settings = root.optJSONObject("settings")?.let(::decodeSettings) ?: AppSettings()
        val savedArray = root.optJSONArray("savedList") ?: JSONArray()
        val savedList = buildList {
            for (i in 0 until savedArray.length()) {
                val itemObj = savedArray.optJSONObject(i) ?: continue
                add(decodeSavedItem(itemObj))
            }
        }
        val imagesObj = root.optJSONObject("backgroundImages")
        val embeddedImages = buildMap {
            if (imagesObj != null) {
                val decoder = Base64.getDecoder()
                val keys = imagesObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val safeName = File(key).name
                    val b64 = imagesObj.optString(key, "")
                    if (safeName.isNotBlank() && b64.isNotBlank()) {
                        runCatching { decoder.decode(b64) }.getOrNull()?.let { bytes ->
                            if (bytes.isNotEmpty()) put(safeName, bytes)
                        }
                    }
                }
            }
        }
        DecodedBackup(
            data = PersistedAppData(config = config, savedList = savedList, settings = settings),
            embeddedImages = embeddedImages
        )
    }

    fun decodeBackup(json: String): Result<PersistedAppData> =
        decodeBackupWithImages(json).map { it.data }

    fun encodeSavedList(list: List<SavedMarquee>): String {
        val array = JSONArray()
        list.forEach { array.put(encodeSavedItem(it)) }
        return array.toString()
    }

    fun decodeSavedList(json: String): List<SavedMarquee> = runCatching {
        val array = JSONArray(json)
        buildList {
            for (i in 0 until array.length()) {
                val itemObj = array.optJSONObject(i) ?: continue
                add(decodeSavedItem(itemObj))
            }
        }
    }.getOrDefault(emptyList())

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}

class MarqueeRepository(private val context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val customFontsDir: File
        get() = File(context.filesDir, "custom_fonts").apply { mkdirs() }

    private val bgImagesDir: File
        get() = File(context.filesDir, "bg_images").apply { mkdirs() }

    fun getCustomFontFile(fileName: String): File = File(customFontsDir, fileName)

    fun getBgImageFile(fileName: String): File = File(bgImagesDir, fileName)

    fun importBackgroundImage(uri: Uri): Result<String> = runCatching {
        // Android 10+ ImageDecoder handles Photo Picker URIs in a single pass,
        // supports HEIC/WebP/PNG/JPEG/HDR, and automatically applies EXIF rotation.
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width
            val srcH = info.size.height
            val maxSide = 1920
            val largest = max(srcW, srcH)
            if (largest > maxSide && srcW > 0 && srcH > 0) {
                val scale = maxSide.toFloat() / largest.toFloat()
                val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }

        val fileName = "${UUID.randomUUID()}.jpg"
        val destFile = getBgImageFile(fileName)
        try {
            destFile.outputStream().use { out ->
                check(decoded.compress(Bitmap.CompressFormat.JPEG, 90, out)) {
                    "圖片寫入失敗"
                }
            }
        } finally {
            decoded.recycle()
        }
        fileName
    }

    fun importCustomFont(uri: Uri): Result<CustomFontEntry> = runCatching {
        val displayName = resolveDisplayName(uri)
        val ext = displayName.substringAfterLast('.', "").lowercase()
        require(ext == "ttf" || ext == "otf" || ext.isEmpty()) {
            "僅支援 .ttf 或 .otf 字體檔案"
        }

        val id = UUID.randomUUID().toString()
        val safeExt = if (ext == "otf") "otf" else "ttf"
        val fileName = "$id.$safeExt"
        val destFile = getCustomFontFile(fileName)

        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: error("無法讀取字體檔案")

        val valid = runCatching {
            val tf = Typeface.createFromFile(destFile)
            val paint = Paint().apply {
                typeface = tf
                textSize = 48f
            }
            paint.measureText("Aa測試") > 0f
        }.getOrDefault(false)

        if (!valid) {
            destFile.delete()
            error("此字體檔案無法在 Android 系統顯示或已損毀")
        }

        val cleanName = displayName
            .substringBeforeLast('.')
            .trim()
            .ifBlank { "自訂字體" }
            .take(18)

        CustomFontEntry(id = id, name = cleanName, fileName = fileName)
    }

    fun deleteCustomFontFile(fileName: String) {
        runCatching { getCustomFontFile(fileName).delete() }
    }

    private fun resolveDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "custom_font.ttf"
    }

    fun load(): PersistedAppData {
        val schemaVersion = prefs.getInt(KEY_SCHEMA_VERSION, 1)
        if (schemaVersion >= 2) {
            val config = prefs.getString(KEY_V2_CONFIG, null)
                ?.let { runCatching { MarqueeJsonCodec.decodeConfig(JSONObject(it)) }.getOrNull() }
                ?: MarqueeConfig()
            val rawSettings = prefs.getString(KEY_V2_SETTINGS, null)
                ?.let { runCatching { MarqueeJsonCodec.decodeSettings(JSONObject(it)) }.getOrNull() }
                ?: AppSettings()
            val existingFonts = rawSettings.customFonts.filter { getCustomFontFile(it.fileName).exists() }
            val settings = rawSettings.copy(customFonts = existingFonts)
            val sanitizedConfig = config.copy(
                customFontId = config.customFontId?.takeIf { id -> existingFonts.any { it.id == id } },
                backgroundImageFileName = config.backgroundImageFileName?.takeIf { getBgImageFile(it).exists() }
            )
            val savedList = prefs.getString(KEY_V2_SAVED_LIST, null)
                ?.let(MarqueeJsonCodec::decodeSavedList)
                ?: emptyList()
            return PersistedAppData(config = sanitizedConfig, savedList = savedList, settings = settings)
        }

        // Seamless migration from v1.0 preferences
        val legacySavedJson = prefs.getString("savedList", "[]") ?: "[]"
        val migratedSaved = MarqueeJsonCodec.decodeSavedList(legacySavedJson)
        val hasLegacyKeys = prefs.contains("inputText") || prefs.contains("savedList")
        val migratedConfig = if (hasLegacyKeys) {
            val legacyObj = JSONObject().apply {
                put("text", prefs.getString("inputText", "在此輸入文字") ?: "在此輸入文字")
                put("size", prefs.getInt("fontSizeLevel", 2))
                put("weight", prefs.getInt("selectedWeightIndex", 0))
                put("color", prefs.getInt("selectedColor", 0xFFFFFFFF.toInt()))
                put("speed", prefs.getInt("speedLevel", 2))
                put("dir", prefs.getString("direction", "RTL") ?: "RTL")
                put("blink", prefs.getBoolean("isBlinking", false))
                put("blinkSpeed", prefs.getInt("blinkSpeedLevel", 2))
            }
            MarqueeJsonCodec.decodeLegacyV1Item(legacyObj)
        } else {
            MarqueeConfig()
        }

        val migratedSettings = if (hasLegacyKeys) {
            val themeName = prefs.getString("appTheme", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
            val customColor = prefs.getInt("customThemeColor", ThemePalettePreset.VIOLET.seedArgb)
            val useDynamic = prefs.getBoolean("useDynamicColors", true)
            AppSettings(
                themeMode = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.SYSTEM,
                useDynamicColors = useDynamic,
                themePreset = if (useDynamic) ThemePalettePreset.VIOLET else ThemePalettePreset.CUSTOM,
                customThemeColorArgb = customColor,
                autoMaxBrightness = prefs.getBoolean("isMaxBrightnessEnabled", true),
                showDeleteConfirmation = prefs.getBoolean("showDeleteConfirmation", true)
            )
        } else {
            AppSettings()
        }

        val migrated = PersistedAppData(
            config = migratedConfig,
            savedList = migratedSaved,
            settings = migratedSettings
        )
        save(migrated)
        return migrated
    }

    fun save(data: PersistedAppData) {
        prefs.edit()
            .putInt(KEY_SCHEMA_VERSION, 2)
            .putString(KEY_V2_CONFIG, MarqueeJsonCodec.encodeConfig(data.config).toString())
            .putString(KEY_V2_SETTINGS, MarqueeJsonCodec.encodeSettings(data.settings).toString())
            .putString(KEY_V2_SAVED_LIST, MarqueeJsonCodec.encodeSavedList(data.savedList))
            .apply()
    }

    fun exportBackupJson(data: PersistedAppData): String {
        val referencedNames = buildSet {
            data.config.backgroundImageFileName?.let(::add)
            data.savedList.forEach { item ->
                item.config.backgroundImageFileName?.let(::add)
            }
        }
        val embeddedImages = buildMap {
            referencedNames.forEach { name ->
                val safeName = File(name).name
                val file = getBgImageFile(safeName)
                if (file.exists() && file.isFile) {
                    runCatching { file.readBytes() }.getOrNull()?.let { bytes ->
                        if (bytes.isNotEmpty()) put(safeName, bytes)
                    }
                }
            }
        }
        return MarqueeJsonCodec.encodeBackup(data, embeddedImages)
    }

    fun restoreBackupJson(json: String): Result<PersistedAppData> =
        MarqueeJsonCodec.decodeBackupWithImages(json).map { decoded ->
            decoded.embeddedImages.forEach { (safeName, bytes) ->
                runCatching {
                    getBgImageFile(File(safeName).name).writeBytes(bytes)
                }
            }
            fun sanitizeConfig(cfg: MarqueeConfig): MarqueeConfig {
                val imgName = cfg.backgroundImageFileName?.let { File(it).name }
                val exists = imgName != null && getBgImageFile(imgName).exists()
                return if (imgName != null && !exists) {
                    cfg.copy(
                        backgroundImageFileName = null,
                        backgroundStyle = if (cfg.backgroundStyle == BackgroundStyle.IMAGE) {
                            BackgroundStyle.SOLID
                        } else {
                            cfg.backgroundStyle
                        }
                    )
                } else {
                    cfg.copy(backgroundImageFileName = imgName)
                }
            }
            decoded.data.copy(
                config = sanitizeConfig(decoded.data.config),
                savedList = decoded.data.savedList.map { item ->
                    item.copy(config = sanitizeConfig(item.config))
                }
            )
        }

    companion object {
        private const val PREFS_NAME = "marquee_prefs"
        private const val KEY_SCHEMA_VERSION = "schema_version"
        private const val KEY_V2_CONFIG = "v2_config"
        private const val KEY_V2_SETTINGS = "v2_settings"
        private const val KEY_V2_SAVED_LIST = "v2_saved_list"
    }
}
