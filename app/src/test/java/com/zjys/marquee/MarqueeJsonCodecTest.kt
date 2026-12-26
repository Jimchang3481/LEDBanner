package com.zjys.marquee

import com.zjys.marquee.data.BuiltInTemplates
import com.zjys.marquee.data.MarqueeJsonCodec
import com.zjys.marquee.data.PersistedAppData
import com.zjys.marquee.model.AppLanguage
import com.zjys.marquee.model.AppSettings
import com.zjys.marquee.model.AppThemeMode
import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.CustomFontEntry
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
import com.zjys.marquee.ui.components.isPointInPolygon
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarqueeJsonCodecTest {

    @Test
    fun backupRoundTrip_preservesConfigDoodlesBackgroundImageAndSettings() {
        val original = PersistedAppData(
            config = MarqueeConfig(
                text = "測試跑馬燈 ✨",
                fontSizeSp = 84f,
                fontId = MarqueeFontId.SERIF,
                customFontId = "font-1",
                fontWeight = MarqueeWeight.BOLD,
                letterSpacingSp = 3.5f,
                textColorArgb = 0xFFFF4081.toInt(),
                outlineColorArgb = 0xFF00E5FF.toInt(),
                backgroundColorArgb = 0xFF0A0014.toInt(),
                secondaryBackgroundColorArgb = 0xFF28004A.toInt(),
                backgroundStyle = BackgroundStyle.IMAGE,
                backgroundImageFileName = "bg-test.jpg",
                backgroundImageDim = 0.45f,
                backgroundImageZoom = 2.1f,
                backgroundImageOffsetX = -0.35f,
                backgroundImageOffsetY = 0.6f,
                speedDpPerSec = 220f,
                scrollMode = ScrollMode.BOUNCE,
                isBlinking = true,
                blinkFrequencyHz = 3.5f,
                textEffect = TextEffect.NEON,
                dotMatrixStyle = DotMatrixStyle.CIRCLE,
                dotMatrixDensity = 0.7f,
                borderLightEnabled = true,
                borderLightColorArgb = 0xFFFFEB3B.toInt(),
                isMirrored = true,
                doodleEnabled = true,
                doodleAspectRatio = 2.16f,
                doodleStrokes = listOf(
                    DoodleStroke(
                        id = "s-1",
                        brushType = DoodleBrushType.HIGHLIGHTER,
                        colorArgb = 0xFF00E5FF.toInt(),
                        widthFraction = 0.03f,
                        points = listOf(
                            NormalizedPoint(0.1f, 0.2f),
                            NormalizedPoint(0.5f, 0.6f),
                            NormalizedPoint(0.8f, 0.3f)
                        )
                    )
                )
            ),
            savedList = listOf(
                SavedMarquee(
                    id = "saved-1",
                    title = "測試收藏",
                    isPinned = true,
                    updatedAtMillis = 1_700_000_000_000L,
                    config = BuiltInTemplates.all.first().config
                )
            ),
            settings = AppSettings(
                language = AppLanguage.ZH_CN,
                themeMode = AppThemeMode.DARK,
                amoledBlack = true,
                useDynamicColors = false,
                themePreset = ThemePalettePreset.CYAN,
                customThemeColorArgb = 0xFF006874.toInt(),
                hapticEnabled = false,
                keepScreenOn = true,
                autoMaxBrightness = false,
                fullscreenExitMode = FullscreenExitMode.LONG_PRESS,
                fullscreenOrientation = FullscreenOrientation.PORTRAIT,
                showDeleteConfirmation = false,
                showTemplates = false,
                quickSymbols = listOf("✨", "🚀", "💖"),
                customFonts = listOf(
                    CustomFontEntry(id = "font-1", name = "手寫字體", fileName = "font-1.ttf")
                )
            )
        )

        val json = MarqueeJsonCodec.encodeBackup(original)
        val decoded = MarqueeJsonCodec.decodeBackup(json).getOrThrow()

        assertEquals(original.config, decoded.config)
        assertEquals(original.savedList, decoded.savedList)
        assertEquals(original.settings, decoded.settings)
    }

    @Test
    fun legacyV1Item_migratesCleanlyToV2Config() {
        val v1Json = JSONObject().apply {
            put("text", "你好世界")
            put("size", 4)
            put("font", 0)
            put("weight", 1)
            put("color", 0xFFFFEB3B.toInt())
            put("speed", 3)
            put("dir", "LTR")
            put("blink", true)
            put("blinkSpeed", 3)
        }

        val migrated = MarqueeJsonCodec.decodeLegacyV1Item(v1Json)

        assertEquals("你好世界", migrated.text)
        assertEquals(80f, migrated.fontSizeSp, 0.01f)
        assertEquals(MarqueeWeight.BOLD, migrated.fontWeight)
        assertEquals(0xFFFFEB3B.toInt(), migrated.textColorArgb)
        assertEquals(150f, migrated.speedDpPerSec, 0.01f)
        assertEquals(ScrollMode.LTR, migrated.scrollMode)
        assertTrue(migrated.isBlinking)
    }

    @Test
    fun invalidBackupJson_returnsFailure() {
        val result = MarqueeJsonCodec.decodeBackup("{ not valid json")
        assertTrue(result.isFailure)
    }

    @Test
    fun builtInTemplates_matchUpdatedNamesAndCopy() {
        val names = BuiltInTemplates.all.map { it.name }
        assertEquals(listOf("演唱會", "機場接機", "復古點陣", "靜音提醒"), names)
        assertEquals("我愛你", BuiltInTemplates.all[0].config.text)
        assertEquals("請安靜 🤫", BuiltInTemplates.all[3].config.text)
    }

    @Test
    fun lassoPointInPolygon_detectsInsideAndOutsideAccurately() {
        val square = listOf(
            NormalizedPoint(0.2f, 0.2f),
            NormalizedPoint(0.8f, 0.2f),
            NormalizedPoint(0.8f, 0.8f),
            NormalizedPoint(0.2f, 0.8f)
        )
        assertTrue(isPointInPolygon(NormalizedPoint(0.5f, 0.5f), square))
        assertFalse(isPointInPolygon(NormalizedPoint(0.1f, 0.1f), square))
        assertFalse(isPointInPolygon(NormalizedPoint(0.9f, 0.5f), square))
    }

    @Test
    fun backupRoundTrip_embedsAndDecodesBackgroundImagesViaBase64() {
        val fakeJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x11, 0x22, 0x33, 0xFF.toByte(), 0xD9.toByte())
        val original = PersistedAppData(
            config = MarqueeConfig(
                backgroundStyle = BackgroundStyle.IMAGE,
                backgroundImageFileName = "hero.jpg"
            )
        )
        val json = MarqueeJsonCodec.encodeBackup(
            data = original,
            embeddedImages = mapOf("hero.jpg" to fakeJpegBytes)
        )
        val decoded = MarqueeJsonCodec.decodeBackupWithImages(json).getOrThrow()

        assertEquals(original.config, decoded.data.config)
        assertTrue(decoded.embeddedImages.containsKey("hero.jpg"))
        assertArrayEquals(fakeJpegBytes, decoded.embeddedImages["hero.jpg"])
    }
}
