package com.zjys.marquee.ui.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zjys.marquee.R
import com.zjys.marquee.model.CustomFontEntry
import com.zjys.marquee.model.MarqueeConfig
import com.zjys.marquee.model.MarqueeFontId
import com.zjys.marquee.model.MarqueeWeight
import java.io.File

@OptIn(ExperimentalTextApi::class)
val GoogleSansFamily: FontFamily = FontFamily(
    Font(
        resId = R.font.googlesans_variablefont_gradopszwght,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.googlesans_variablefont_gradopszwght,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.googlesans_variablefont_gradopszwght,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.googlesans_variablefont_gradopszwght,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

fun MarqueeFontId.toFontFamily(): FontFamily = when (this) {
    MarqueeFontId.SANS -> FontFamily.SansSerif
    MarqueeFontId.GOOGLE_SANS -> GoogleSansFamily
    MarqueeFontId.SERIF -> FontFamily.Serif
    MarqueeFontId.MONOSPACE -> FontFamily.Monospace
}

fun MarqueeWeight.toComposeWeight(): FontWeight = FontWeight(numericWeight)

private val customFontCache = mutableMapOf<String, FontFamily>()

fun loadCustomFontFamily(context: Context, entry: CustomFontEntry): FontFamily? {
    customFontCache[entry.fileName]?.let { return it }
    val file = File(File(context.filesDir, "custom_fonts"), entry.fileName)
    if (!file.exists()) return null
    return runCatching {
        val tf = Typeface.createFromFile(file)
        FontFamily(tf).also { customFontCache[entry.fileName] = it }
    }.getOrNull()
}

@Composable
fun rememberMarqueeFontFamily(
    config: MarqueeConfig,
    customFonts: List<CustomFontEntry>
): FontFamily {
    val context = LocalContext.current
    val customEntry = remember(config.customFontId, customFonts) {
        config.customFontId?.let { id -> customFonts.firstOrNull { it.id == id } }
    }
    return remember(config.fontId, customEntry) {
        if (customEntry != null) {
            loadCustomFontFamily(context, customEntry) ?: config.fontId.toFontFamily()
        } else {
            config.fontId.toFontFamily()
        }
    }
}

val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = GoogleSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
