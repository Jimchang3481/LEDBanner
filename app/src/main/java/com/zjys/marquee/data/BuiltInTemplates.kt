package com.zjys.marquee.data

import com.zjys.marquee.model.BackgroundStyle
import com.zjys.marquee.model.DotMatrixStyle
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.MarqueeFontId
import com.zjys.marquee.model.MarqueeTemplate
import com.zjys.marquee.model.MarqueeWeight
import com.zjys.marquee.model.ScrollMode
import com.zjys.marquee.model.TextEffect

object BuiltInTemplates {
    val all: List<MarqueeTemplate> = listOf(
        MarqueeTemplate(
            id = "concert",
            name = "演唱會",
            config = MarqueeConfig(
                text = "我愛你",
                fontSizeSp = 76f,
                fontId = MarqueeFontId.SANS,
                fontWeight = MarqueeWeight.BLACK,
                letterSpacingSp = 3f,
                textColorArgb = 0xFFFF4081.toInt(),
                outlineColorArgb = 0xFFFFFFFF.toInt(),
                backgroundColorArgb = 0xFF0D001A.toInt(),
                secondaryBackgroundColorArgb = 0xFF2A0047.toInt(),
                backgroundStyle = BackgroundStyle.GRADIENT,
                speedDpPerSec = 165f,
                scrollMode = ScrollMode.RTL,
                textEffect = TextEffect.NEON,
                dotMatrixStyle = DotMatrixStyle.NONE,
                borderLightEnabled = true,
                borderLightColorArgb = 0xFFFF4081.toInt()
            )
        ),
        MarqueeTemplate(
            id = "airport_pickup",
            name = "機場接機",
            config = MarqueeConfig(
                text = "歡迎回來 WELCOME ✈️",
                fontSizeSp = 76f,
                fontId = MarqueeFontId.SANS,
                fontWeight = MarqueeWeight.BOLD,
                letterSpacingSp = 1.5f,
                textColorArgb = 0xFFFFEB3B.toInt(),
                backgroundColorArgb = 0xFF000000.toInt(),
                backgroundStyle = BackgroundStyle.SOLID,
                speedDpPerSec = 115f,
                scrollMode = ScrollMode.RTL,
                textEffect = TextEffect.NONE,
                dotMatrixStyle = DotMatrixStyle.NONE,
                borderLightEnabled = false
            )
        ),
        MarqueeTemplate(
            id = "retro_matrix",
            name = "復古點陣",
            config = MarqueeConfig(
                text = "正在播放 · 復古點陣",
                fontSizeSp = 64f,
                fontId = MarqueeFontId.MONOSPACE,
                fontWeight = MarqueeWeight.BOLD,
                letterSpacingSp = 2f,
                textColorArgb = 0xFFFF9800.toInt(),
                backgroundColorArgb = 0xFF050505.toInt(),
                backgroundStyle = BackgroundStyle.SOLID,
                speedDpPerSec = 140f,
                scrollMode = ScrollMode.RTL,
                textEffect = TextEffect.NEON,
                dotMatrixStyle = DotMatrixStyle.CIRCLE,
                dotMatrixDensity = 0.55f,
                borderLightEnabled = false
            )
        ),
        MarqueeTemplate(
            id = "silent_reminder",
            name = "靜音提醒",
            config = MarqueeConfig(
                text = "請安靜 🤫",
                fontSizeSp = 64f,
                fontId = MarqueeFontId.SERIF,
                fontWeight = MarqueeWeight.BOLD,
                letterSpacingSp = 3f,
                textColorArgb = 0xFFE0F7FA.toInt(),
                outlineColorArgb = 0xFF00ACC1.toInt(),
                backgroundColorArgb = 0xFF0D1B2A.toInt(),
                secondaryBackgroundColorArgb = 0xFF1B263B.toInt(),
                backgroundStyle = BackgroundStyle.GRADIENT,
                speedDpPerSec = 0f,
                scrollMode = ScrollMode.STATIC,
                textEffect = TextEffect.OUTLINE,
                dotMatrixStyle = DotMatrixStyle.NONE,
                borderLightEnabled = false
            )
        )
    )
}
