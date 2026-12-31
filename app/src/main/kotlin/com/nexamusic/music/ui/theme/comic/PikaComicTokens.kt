package com.nexamusic.music.ui.theme.comic

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import android.util.Base64
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.R
import com.nexamusic.music.ui.ios.foundation.IosColors
import com.nexamusic.music.ui.ios.foundation.IosTypography
import com.nexamusic.music.ui.theme.ChillaxFontFamily
import com.nexamusic.music.ui.theme.GoogleSansFontFamily
import com.nexamusic.music.ui.theme.OutfitFontFamily
import com.nexamusic.music.ui.theme.PlusJakartaSansFontFamily
import org.json.JSONObject

/**
 * Foundational design tokens & single source of truth for
 * **PIKA MUSIC — COMIC UNIVERSE 2.0** (Premium Manga / Japanese Editorial / Retro Pop-Art).
 */
object PikaComicTokens {
    // Primary paper backgrounds (default: Classic Red Comic)
    val WarmIvory = Color(0xFFFFFDF2)
    val VintagePaper = Color(0xFFF5F0DF)
    val SoftCream = Color(0xFFEEE9D9)

    // Primary ink
    val InkBlack = Color(0xFF171511)
    val DeepBlack = Color(0xFF080807)

    // Comic accent colours
    val PopRed = Color(0xFFE51E2A)
    val DarkCrimson = Color(0xFFA50F24)
    val MidnightBlue = Color(0xFF172B58)
    val ElectricBlue = Color(0xFF263E7C)
    val MutedViolet = Color(0xFF59416D)

    // Secondary print tones
    val PaperGrey = Color(0xFFD7D2C6)
    val InkGrey = Color(0xFF6B665D)
    val MutedBeige = Color(0xFFBEB8A9)

    // Locally bundled fonts (res/font/)
    val BbhBartleFont: FontFamily = FontFamily(
        Font(R.font.bbh_bartle_regular, FontWeight.Normal),
        Font(R.font.bbh_bartle_regular, FontWeight.Bold),
        Font(R.font.bbh_bartle_regular, FontWeight.ExtraBold),
        Font(R.font.bbh_bartle_regular, FontWeight.Black),
    )
    val DisplayFont: FontFamily = BbhBartleFont
    val ScriptFont: FontFamily = FontFamily.Cursive
    val EditorialSerifFont: FontFamily = FontFamily.Serif
    val BodyFont: FontFamily = PlusJakartaSansFontFamily
}

/** 6 cohesive presets belonging to the same Comic Universe 2.0 editorial system. */
enum class ComicPreset(
    val displayName: String,
    val subtitle: String,
    val tag: String,
    val paper: Color,
    val vintagePaper: Color,
    val cream: Color,
    val ink: Color,
    val deepInk: Color,
    val accent: Color,
    val secondary: Color,
    val darkAccent: Color,
    val paperGrey: Color,
    val inkGrey: Color,
    val bgStyle: ComicBgStyle = ComicBgStyle.IVORY_PAPER,
    val isDark: Boolean = false,
) {
    CLASSIC_RED(
        displayName = "Classic Red Comic",
        subtitle = "Warm ivory stock, sumi ink & pop-red plates",
        tag = "FLAGSHIP",
        paper = Color(0xFFFFFDF2),
        vintagePaper = Color(0xFFF5F0DF),
        cream = Color(0xFFEEE9D9),
        ink = Color(0xFF171511),
        deepInk = Color(0xFF080807),
        accent = Color(0xFFE51E2A),
        secondary = Color(0xFF172B58),
        darkAccent = Color(0xFFA50F24),
        paperGrey = Color(0xFFD7D2C6),
        inkGrey = Color(0xFF6B665D),
        bgStyle = ComicBgStyle.IVORY_PAPER,
    ),
    MIDNIGHT_MANGA(
        displayName = "Midnight Blue Manga",
        subtitle = "Japanese tankōbon cream & deep indigo ink",
        tag = "MANGA",
        paper = Color(0xFFF7F8FB),
        vintagePaper = Color(0xFFECEFF5),
        cream = Color(0xFFE3E7F0),
        ink = Color(0xFF0E131D),
        deepInk = Color(0xFF070A10),
        accent = Color(0xFF172B58),
        secondary = Color(0xFFD62828),
        darkAccent = Color(0xFF0D1B3A),
        paperGrey = Color(0xFFCCD2DE),
        inkGrey = Color(0xFF5D6675),
        bgStyle = ComicBgStyle.PURE_MANGA,
    ),
    VINTAGE_NEWS(
        displayName = "Vintage Newspaper",
        subtitle = "Aged broadsheet newsprint & editorial rust",
        tag = "PRINT",
        paper = Color(0xFFF1E9D6),
        vintagePaper = Color(0xFFE7DEC7),
        cream = Color(0xFFDDD2B8),
        ink = Color(0xFF1D1B18),
        deepInk = Color(0xFF0D0C0A),
        accent = Color(0xFFB53B2A),
        secondary = Color(0xFF2E3A46),
        darkAccent = Color(0xFF7E2418),
        paperGrey = Color(0xFFCBBFA3),
        inkGrey = Color(0xFF625B4E),
        bgStyle = ComicBgStyle.VINTAGE_NEWSPRINT,
    ),
    MONO_INK(
        displayName = "Monochrome Ink",
        subtitle = "Pure gallery paper & sumi black restraint",
        tag = "MONO",
        paper = Color(0xFFFAF9F5),
        vintagePaper = Color(0xFFF0EEE8),
        cream = Color(0xFFE6E3DB),
        ink = Color(0xFF111110),
        deepInk = Color(0xFF050504),
        accent = Color(0xFF171511),
        secondary = Color(0xFF47443E),
        darkAccent = Color(0xFF050504),
        paperGrey = Color(0xFFD1CEC5),
        inkGrey = Color(0xFF69665E),
        bgStyle = ComicBgStyle.PURE_MANGA,
    ),
    IVORY_EDITORIAL(
        displayName = "Ivory Editorial",
        subtitle = "Alternative music magazine & deep burgundy",
        tag = "ZINE",
        paper = Color(0xFFFCFBF4),
        vintagePaper = Color(0xFFF2EFE3),
        cream = Color(0xFFE9E4D5),
        ink = Color(0xFF201B16),
        deepInk = Color(0xFF0E0B09),
        accent = Color(0xFF8E1B2F),
        secondary = Color(0xFF1B2D4F),
        darkAccent = Color(0xFF5D111F),
        paperGrey = Color(0xFFD4CEBE),
        inkGrey = Color(0xFF6E675C),
        bgStyle = ComicBgStyle.WARM_CREAM,
    ),
    CRIMSON_POP(
        displayName = "Crimson Pop-Art",
        subtitle = "Warm poster stock, crimson & cobalt plates",
        tag = "POP",
        paper = Color(0xFFFFF8EE),
        vintagePaper = Color(0xFFF6ECDD),
        cream = Color(0xFFEDE0CC),
        ink = Color(0xFF12100E),
        deepInk = Color(0xFF060505),
        accent = Color(0xFFC8102E),
        secondary = Color(0xFF0F4C81),
        darkAccent = Color(0xFF870A1F),
        paperGrey = Color(0xFFD6CBB9),
        inkGrey = Color(0xFF6B6257),
        bgStyle = ComicBgStyle.WARM_CREAM,
    ),
    MIDNIGHT_INK(
        displayName = "Midnight Ink (Dark)",
        subtitle = "Inverted night reading sumi paper & bone ink",
        tag = "NIGHT",
        paper = Color(0xFF141311),
        vintagePaper = Color(0xFF1D1B18),
        cream = Color(0xFF26231F),
        ink = Color(0xFFEFEAD9),
        deepInk = Color(0xFFF8F4E8),
        accent = Color(0xFFD9363E),
        secondary = Color(0xFF2B4170),
        darkAccent = Color(0xFF9C2026),
        paperGrey = Color(0xFF33302A),
        inkGrey = Color(0xFFA7A092),
        bgStyle = ComicBgStyle.IVORY_PAPER,
        isDark = true,
    ),
    CYBER_SUMI(
        displayName = "Cyber Sumi (Dark)",
        subtitle = "Charcoal ink stock, cyan & crimson spot plates",
        tag = "CYBER",
        paper = Color(0xFF0E1117),
        vintagePaper = Color(0xFF161B24),
        cream = Color(0xFF1E2531),
        ink = Color(0xFFEDF2F8),
        deepInk = Color(0xFFF7FAFF),
        accent = Color(0xFF00D1FF),
        secondary = Color(0xFFFF2E55),
        darkAccent = Color(0xFF008FAD),
        paperGrey = Color(0xFF293242),
        inkGrey = Color(0xFF9BA6B8),
        bgStyle = ComicBgStyle.IVORY_PAPER,
        isDark = true,
    ),
    SAKURA_ZINE(
        displayName = "Blossom Zine",
        subtitle = "Soft blush rag paper, burgundy & plum ink",
        tag = "ZINE",
        paper = Color(0xFFFFF6F6),
        vintagePaper = Color(0xFFF8EAEA),
        cream = Color(0xFFF0DEDE),
        ink = Color(0xFF221318),
        deepInk = Color(0xFF12080B),
        accent = Color(0xFFB5204B),
        secondary = Color(0xFF5D3A64),
        darkAccent = Color(0xFF7D1433),
        paperGrey = Color(0xFFDECCCC),
        inkGrey = Color(0xFF7A5E66),
        bgStyle = ComicBgStyle.WARM_CREAM,
    ),
    GOLDEN_VINYL(
        displayName = "Golden Vinyl",
        subtitle = "Warm cream sleeve, antique gold & obsidian",
        tag = "GOLD",
        paper = Color(0xFFFDF8EB),
        vintagePaper = Color(0xFFF4EBD4),
        cream = Color(0xFFEBE0C3),
        ink = Color(0xFF19150E),
        deepInk = Color(0xFF0A0805),
        accent = Color(0xFFC48B1C),
        secondary = Color(0xFF2E2A24),
        darkAccent = Color(0xFF8C6111),
        paperGrey = Color(0xFFD5C9AA),
        inkGrey = Color(0xFF6B624F),
        bgStyle = ComicBgStyle.WARM_CREAM,
    ),
}

enum class ComicBgStyle(val label: String, val paperColor: Color, val vintageColor: Color, val creamColor: Color) {
    IVORY_PAPER("Ivory Paper", Color(0xFFFFFDF2), Color(0xFFF5F0DF), Color(0xFFEEE9D9)),
    VINTAGE_NEWSPRINT("Newsprint", Color(0xFFF1E9D6), Color(0xFFE7DEC7), Color(0xFFDDD2B8)),
    WARM_CREAM("Warm Cream", Color(0xFFFFF8EE), Color(0xFFF6ECDD), Color(0xFFEDE0CC)),
    PURE_MANGA("Manga White", Color(0xFFFAF9F6), Color(0xFFF1EFEA), Color(0xFFE7E5DE)),
}

enum class ComicDisplayFont(val label: String) {
    BBH_BARTLE("Bartle Editorial"),
    CHILLAX_BOLD("Chillax Display"),
    OUTFIT_HEAVY("Outfit Heavy"),
    GOOGLE_SANS("Geometric Sans"),
    ;
    fun toFontFamily(): FontFamily = when (this) {
        BBH_BARTLE -> PikaComicTokens.BbhBartleFont
        CHILLAX_BOLD -> ChillaxFontFamily
        OUTFIT_HEAVY -> OutfitFontFamily
        GOOGLE_SANS -> GoogleSansFontFamily
    }
}

enum class ComicSecondaryFont(val label: String) {
    SCRIPT_CURSIVE("Calligraphic"),
    EDITORIAL_SERIF("Magazine Serif"),
    CHILLAX_MEDIUM("Chillax Soft"),
    PLUS_JAKARTA("Clean Sans"),
    ;
    fun toFontFamily(): FontFamily = when (this) {
        SCRIPT_CURSIVE -> PikaComicTokens.ScriptFont
        EDITORIAL_SERIF -> PikaComicTokens.EditorialSerifFont
        CHILLAX_MEDIUM -> ChillaxFontFamily
        PLUS_JAKARTA -> PlusJakartaSansFontFamily
    }
    fun defaultStyle(): FontStyle = when (this) {
        SCRIPT_CURSIVE, EDITORIAL_SERIF -> FontStyle.Italic
        CHILLAX_MEDIUM, PLUS_JAKARTA -> FontStyle.Normal
    }
}

enum class ComicAnimationMode(val label: String) {
    OFF("Off"),
    SUBTLE("Subtle"),
    FULL("Full"),
}

enum class ComicSeekbarStyle(val label: String) {
    CINEMA_REEL("Cinema Reel"),
    MANGA_WAVEFORM("Ink Waveform"),
}

/**
 * Ensures artwork-adaptive accent colours always stay legible against both
 * light paper stock and dark sumi stock (prevents muddy/washed-out accents).
 */
fun clampAccentContrast(raw: Color, isDark: Boolean): Color {
    val lum = raw.luminance()
    val r = raw.red
    val g = raw.green
    val b = raw.blue
    return when {
        isDark && lum < 0.16f -> Color(
            red = (r * 0.55f + 0.45f).coerceIn(0f, 1f),
            green = (g * 0.55f + 0.45f).coerceIn(0f, 1f),
            blue = (b * 0.55f + 0.45f).coerceIn(0f, 1f),
        )
        !isDark && lum > 0.58f -> Color(
            red = (r * 0.58f).coerceIn(0f, 1f),
            green = (g * 0.58f).coerceIn(0f, 1f),
            blue = (b * 0.58f).coerceIn(0f, 1f),
        )
        else -> raw
    }
}

/**
 * All live, persisted customization controls for Comic Universe 3.0.
 * Stored as a single compact JSON string in DataStore (`PikaComicConfigKey`).
 */
@Immutable
data class ComicUniverseConfig(
    val preset: ComicPreset = ComicPreset.CLASSIC_RED,
    val textureIntensity: Float = 0.25f,
    val halftoneDensity: Float = 0.22f,
    val paperGrainIntensity: Float = 0.22f,
    val inkThicknessDp: Float = 1.6f,
    val borderIrregularity: Float = 0.15f,
    val artworkTreatment: Float = 0.15f,
    val bgStyle: ComicBgStyle = ComicBgStyle.IVORY_PAPER,
    val customAccentArgb: Int = 0, // 0 = follow preset accent
    val displayFont: ComicDisplayFont = ComicDisplayFont.BBH_BARTLE,
    val secondaryFont: ComicSecondaryFont = ComicSecondaryFont.SCRIPT_CURSIVE,
    val animationMode: ComicAnimationMode = ComicAnimationMode.SUBTLE,
    val shadowIntensity: Float = 0.20f,
    val topographicVisible: Boolean = false,
    val decorationsVisible: Boolean = false,
    val artworkAdaptiveAccent: Boolean = true,
    val seekbarStyle: ComicSeekbarStyle = ComicSeekbarStyle.MANGA_WAVEFORM,
    val showLyricRibbon: Boolean = true,
    val cmykFlashEnabled: Boolean = true,
    val autoDayNight: Boolean = false,
    val dayPreset: ComicPreset = ComicPreset.CLASSIC_RED,
    val nightPreset: ComicPreset = ComicPreset.MIDNIGHT_INK,
    val showSpectrumVisualizer: Boolean = true,
    val playerTextureScale: Float = 1.0f,
    val libraryTextureScale: Float = 0.7f,
    val lyricsTextureScale: Float = 0.5f,
) {
    /** Resolves active preset respecting optional Auto Day/Night switching. */
    fun effectivePreset(systemDark: Boolean): ComicPreset =
        if (autoDayNight) (if (systemDark) nightPreset else dayPreset) else preset

    fun isDarkPreset(systemDark: Boolean = false): Boolean = effectivePreset(systemDark).isDark

    fun resolvePalette(systemDark: Boolean = false): PikaComicPalette {
        val activePreset = effectivePreset(systemDark)
        val accent = if (customAccentArgb != 0) Color(customAccentArgb) else activePreset.accent
        val usePresetPaper = activePreset.isDark || bgStyle == activePreset.bgStyle
        return PikaComicPalette(
            paper = if (usePresetPaper) activePreset.paper else bgStyle.paperColor,
            vintagePaper = if (usePresetPaper) activePreset.vintagePaper else bgStyle.vintageColor,
            cream = if (usePresetPaper) activePreset.cream else bgStyle.creamColor,
            ink = activePreset.ink,
            deepInk = activePreset.deepInk,
            red = accent,
            crimson = activePreset.darkAccent,
            blue = activePreset.secondary,
            electricBlue = activePreset.secondary.copy(alpha = 0.85f),
            violet = Color(0xFF59416D),
            paperGrey = activePreset.paperGrey,
            inkGrey = activePreset.inkGrey,
            beige = PikaComicTokens.MutedBeige,
        )
    }

    fun applyPreset(next: ComicPreset): ComicUniverseConfig = copy(
        preset = next,
        bgStyle = next.bgStyle,
        customAccentArgb = 0,
    )

    fun encode(): String = runCatching {
        JSONObject().apply {
            put("preset", preset.name)
            put("texture", textureIntensity.toDouble())
            put("halftone", halftoneDensity.toDouble())
            put("grain", paperGrainIntensity.toDouble())
            put("ink", inkThicknessDp.toDouble())
            put("irreg", borderIrregularity.toDouble())
            put("art", artworkTreatment.toDouble())
            put("bg", bgStyle.name)
            put("accent", customAccentArgb)
            put("dispFont", displayFont.name)
            put("secFont", secondaryFont.name)
            put("anim", animationMode.name)
            put("shadow", shadowIntensity.toDouble())
            put("topo", topographicVisible)
            put("deco", decorationsVisible)
            put("adapt", artworkAdaptiveAccent)
            put("seek", seekbarStyle.name)
            put("ribbon", showLyricRibbon)
            put("cmyk", cmykFlashEnabled)
            put("autoDN", autoDayNight)
            put("dayP", dayPreset.name)
            put("nightP", nightPreset.name)
            put("spec", showSpectrumVisualizer)
            put("ptex", playerTextureScale.toDouble())
            put("ltex", libraryTextureScale.toDouble())
            put("ytex", lyricsTextureScale.toDouble())
        }.toString()
    }.getOrDefault("")

    fun exportCode(): String = runCatching {
        "PIKA4:" + Base64.encodeToString(encode().toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE)
    }.getOrDefault("")

    companion object {
        val Default = ComicUniverseConfig()

        fun importCode(code: String): ComicUniverseConfig? {
            val cleaned = code.trim().removePrefix("PIKA4:").removePrefix("PIKA3:")
            if (cleaned.isBlank()) return null
            return runCatching {
                val json = String(Base64.decode(cleaned, Base64.NO_WRAP or Base64.URL_SAFE), Charsets.UTF_8)
                JSONObject(json) // Validate JSON before decoding
                decode(json)
            }.getOrNull()
        }

        fun decode(raw: String): ComicUniverseConfig {
            if (raw.isBlank()) return Default
            return runCatching {
                val o = JSONObject(raw)
                val preset = runCatching { ComicPreset.valueOf(o.optString("preset")) }.getOrDefault(ComicPreset.CLASSIC_RED)
                ComicUniverseConfig(
                    preset = preset,
                    textureIntensity = o.optDouble("texture", 0.25).toFloat().coerceIn(0f, 1f),
                    halftoneDensity = o.optDouble("halftone", 0.22).toFloat().coerceIn(0f, 1f),
                    paperGrainIntensity = o.optDouble("grain", 0.22).toFloat().coerceIn(0f, 1f),
                    inkThicknessDp = o.optDouble("ink", 1.6).toFloat().coerceIn(1f, 4f),
                    borderIrregularity = o.optDouble("irreg", 0.15).toFloat().coerceIn(0f, 1f),
                    artworkTreatment = o.optDouble("art", 0.15).toFloat().coerceIn(0f, 1f),
                    bgStyle = runCatching { ComicBgStyle.valueOf(o.optString("bg")) }.getOrDefault(preset.bgStyle),
                    customAccentArgb = o.optInt("accent", 0),
                    displayFont = runCatching { ComicDisplayFont.valueOf(o.optString("dispFont")) }.getOrDefault(ComicDisplayFont.BBH_BARTLE),
                    secondaryFont = runCatching { ComicSecondaryFont.valueOf(o.optString("secFont")) }.getOrDefault(ComicSecondaryFont.SCRIPT_CURSIVE),
                    animationMode = runCatching { ComicAnimationMode.valueOf(o.optString("anim")) }.getOrDefault(ComicAnimationMode.SUBTLE),
                    shadowIntensity = o.optDouble("shadow", 0.20).toFloat().coerceIn(0f, 1f),
                    topographicVisible = o.optBoolean("topo", false),
                    decorationsVisible = o.optBoolean("deco", false),
                    artworkAdaptiveAccent = o.optBoolean("adapt", true),
                    seekbarStyle = runCatching { ComicSeekbarStyle.valueOf(o.optString("seek")) }.getOrDefault(ComicSeekbarStyle.MANGA_WAVEFORM),
                    showLyricRibbon = o.optBoolean("ribbon", true),
                    cmykFlashEnabled = o.optBoolean("cmyk", true),
                    autoDayNight = o.optBoolean("autoDN", false),
                    dayPreset = runCatching { ComicPreset.valueOf(o.optString("dayP")) }.getOrDefault(ComicPreset.CLASSIC_RED),
                    nightPreset = runCatching { ComicPreset.valueOf(o.optString("nightP")) }.getOrDefault(ComicPreset.MIDNIGHT_INK),
                    showSpectrumVisualizer = o.optBoolean("spec", true),
                    playerTextureScale = o.optDouble("ptex", 1.0).toFloat().coerceIn(0f, 1f),
                    libraryTextureScale = o.optDouble("ltex", 0.7).toFloat().coerceIn(0f, 1f),
                    lyricsTextureScale = o.optDouble("ytex", 0.5).toFloat().coerceIn(0f, 1f),
                )
            }.getOrDefault(Default)
        }
    }
}

@Immutable
data class PikaComicPalette(
    val paper: Color = PikaComicTokens.WarmIvory,
    val vintagePaper: Color = PikaComicTokens.VintagePaper,
    val cream: Color = PikaComicTokens.SoftCream,
    val ink: Color = PikaComicTokens.InkBlack,
    val deepInk: Color = PikaComicTokens.DeepBlack,
    val red: Color = PikaComicTokens.PopRed,
    val crimson: Color = PikaComicTokens.DarkCrimson,
    val blue: Color = PikaComicTokens.MidnightBlue,
    val electricBlue: Color = PikaComicTokens.ElectricBlue,
    val violet: Color = PikaComicTokens.MutedViolet,
    val paperGrey: Color = PikaComicTokens.PaperGrey,
    val inkGrey: Color = PikaComicTokens.InkGrey,
    val beige: Color = PikaComicTokens.MutedBeige,
)

/** True everywhere inside the app while **Pika Comic — Universal Edition** OR **Ronin Blade** is active. */
val LocalPikaComicEnabled = compositionLocalOf { false }

/** True specifically when the 2nd exclusive Special Theme (**Ronin Blade — Universal Edition**) is active. */
val LocalPikaRoninEnabled = compositionLocalOf { false }

/** Dedicated Obsidian Lacquer, Blood Crimson & Antique Gold palette for **Ronin Blade**. */
object RoninBladeColors {
    val Obsidian = Color(0xFF090607)
    val DeepLacquer = Color(0xFF120A0B)
    val EmberCard = Color(0xFF1B0F11)
    val BloodCrimson = Color(0xFFD61F2C)
    val SoftCrimson = Color(0xFFEF5350)
    val DeepCrimson = Color(0xFF7A1119)
    val AntiqueGold = Color(0xFFC9A45C)
    val BoneIvory = Color(0xFFF4ECE4)
    val MutedAsh = Color(0xFF8F827B)
    val Divider = Color(0xFF3A2426)

    fun toComicPalette(accentOverride: Color? = null): PikaComicPalette = PikaComicPalette(
        paper = Obsidian,
        vintagePaper = DeepLacquer,
        cream = EmberCard,
        ink = BoneIvory,
        deepInk = AntiqueGold,
        red = accentOverride ?: BloodCrimson,
        crimson = DeepCrimson,
        blue = AntiqueGold,
        electricBlue = SoftCrimson,
        violet = Color(0xFF6B2D3C),
        paperGrey = Divider,
        inkGrey = MutedAsh,
        beige = Color(0xFF5A4535),
    )
}

/** Active Pika Comic palette tokens (updates live from preset + custom accent + paper style). */
val LocalPikaComicPalette = compositionLocalOf { PikaComicPalette() }

/** Active Comic Universe 2.0 customization configuration. */
val LocalComicConfig = compositionLocalOf { ComicUniverseConfig.Default }

/** Curated accent swatches offered inside the Comic Customization Studio. */
val ComicAccentSwatches = listOf(
    Color(0xFFE51E2A), // Pop Red
    Color(0xFF172B58), // Midnight Blue
    Color(0xFF8E1B2F), // Editorial Burgundy
    Color(0xFFB53B2A), // Newsprint Rust
    Color(0xFF0F4C81), // Cobalt Print
    Color(0xFF171511), // Pure Sumi Ink
    Color(0xFF2B675B), // Vintage Jade
    Color(0xFF6B3F69), // Plum Zine
)

/** Maps all semantic iOS/HIG tokens to the active editorial paper & ink universe. */
fun comicIosColors(
    accent: Color = PikaComicTokens.PopRed,
    palette: PikaComicPalette = PikaComicPalette(red = accent),
    isDark: Boolean = false,
): IosColors = IosColors(
    isDark = isDark,
    systemRed = palette.red,
    systemOrange = Color(0xFFD96B27),
    systemYellow = Color(0xFFE6B422),
    systemGreen = Color(0xFF2E7D32),
    systemMint = Color(0xFF2A9D8F),
    systemTeal = Color(0xFF265C7C),
    systemCyan = palette.electricBlue,
    systemBlue = palette.blue,
    systemIndigo = palette.electricBlue,
    systemPurple = palette.violet,
    systemPink = palette.crimson,
    systemBrown = Color(0xFF6B5344),
    systemGray = palette.inkGrey,
    systemGray2 = palette.beige,
    systemGray3 = palette.paperGrey,
    systemGray4 = palette.paperGrey.copy(alpha = 0.7f),
    systemGray5 = palette.cream,
    systemGray6 = palette.vintagePaper,
    label = palette.ink,
    secondaryLabel = palette.inkGrey,
    tertiaryLabel = palette.inkGrey.copy(alpha = 0.7f),
    quaternaryLabel = palette.paperGrey,
    placeholderText = palette.inkGrey,
    systemFill = palette.cream,
    secondarySystemFill = palette.paperGrey,
    tertiarySystemFill = palette.vintagePaper,
    quaternarySystemFill = palette.paper,
    separator = palette.ink.copy(alpha = 0.24f),
    opaqueSeparator = palette.ink,
    systemBackground = palette.paper,
    secondarySystemBackground = palette.vintagePaper,
    tertiarySystemBackground = palette.cream,
    systemGroupedBackground = palette.vintagePaper,
    secondarySystemGroupedBackground = palette.paper,
    tertiarySystemGroupedBackground = palette.cream,
    accent = accent,
)

/** Material 3 color scheme aligned strictly with the active editorial paper & ink system. */
fun comicMaterialColorScheme(
    accent: Color = PikaComicTokens.PopRed,
    palette: PikaComicPalette = PikaComicPalette(red = accent),
    isDark: Boolean = false,
): ColorScheme = if (isDark) {
    darkColorScheme(
        primary = palette.ink,
        onPrimary = palette.paper,
        primaryContainer = accent,
        onPrimaryContainer = palette.ink,
        secondary = palette.blue,
        onSecondary = palette.ink,
        secondaryContainer = palette.cream,
        onSecondaryContainer = palette.ink,
        tertiary = palette.violet,
        onTertiary = palette.ink,
        background = palette.paper,
        onBackground = palette.ink,
        surface = palette.paper,
        onSurface = palette.ink,
        surfaceVariant = palette.vintagePaper,
        onSurfaceVariant = palette.inkGrey,
        surfaceContainerLowest = palette.paper,
        surfaceContainerLow = palette.vintagePaper,
        surfaceContainer = palette.cream,
        surfaceContainerHigh = palette.paperGrey,
        surfaceContainerHighest = palette.paperGrey,
        outline = palette.ink,
        outlineVariant = palette.ink.copy(alpha = 0.28f),
        error = palette.crimson,
        onError = palette.ink,
    )
} else {
    lightColorScheme(
        primary = palette.ink,
        onPrimary = palette.paper,
        primaryContainer = accent,
        onPrimaryContainer = palette.paper,
        secondary = palette.blue,
        onSecondary = palette.paper,
        secondaryContainer = palette.cream,
        onSecondaryContainer = palette.ink,
        tertiary = palette.violet,
        onTertiary = palette.paper,
        background = palette.paper,
        onBackground = palette.ink,
        surface = palette.paper,
        onSurface = palette.ink,
        surfaceVariant = palette.vintagePaper,
        onSurfaceVariant = palette.inkGrey,
        surfaceContainerLowest = palette.paper,
        surfaceContainerLow = palette.vintagePaper,
        surfaceContainer = palette.cream,
        surfaceContainerHigh = palette.paperGrey,
        surfaceContainerHighest = palette.beige,
        outline = palette.ink,
        outlineVariant = palette.ink.copy(alpha = 0.35f),
        error = palette.crimson,
        onError = palette.paper,
    )
}

/**
 * Subtle editorial print / duotone color filter for album covers driven by Studio's
 * Artwork Treatment slider (`0f..0.25f` = untouched full-color artwork).
 */
fun createComicDuotoneFilter(treatment: Float): ColorFilter? {
    if (treatment <= 0.28f) return null
    val sat = (1f - (treatment - 0.28f) * 1.1f).coerceIn(0.15f, 1f)
    val matrix = ColorMatrix().apply { setToSaturation(sat) }
    return ColorFilter.colorMatrix(matrix)
}

/** Editorial comic typography: bold display + expressive secondary + crisp body. */
fun comicIosTypography(
    config: ComicUniverseConfig = ComicUniverseConfig.Default,
): IosTypography {
    val disp = config.displayFont.toFontFamily()
    val sec = config.secondaryFont.toFontFamily()
    val secStyle = config.secondaryFont.defaultStyle()
    val body = PikaComicTokens.BodyFont
    return IosTypography(
        largeTitle = TextStyle(fontFamily = disp, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.6).sp),
        title = TextStyle(fontFamily = disp, fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.4).sp),
        title2 = TextStyle(fontFamily = disp, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
        title3 = TextStyle(fontFamily = body, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.15).sp),
        headline = TextStyle(fontFamily = body, fontSize = 15.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
        subheadline = TextStyle(fontFamily = sec, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontStyle = secStyle),
        body = TextStyle(fontFamily = body, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
        callout = TextStyle(fontFamily = body, fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold),
        footnote = TextStyle(fontFamily = body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
        caption = TextStyle(fontFamily = body, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.4.sp),
        caption2 = TextStyle(fontFamily = body, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
    )
}

fun comicMaterialTypography(
    config: ComicUniverseConfig = ComicUniverseConfig.Default,
): Typography {
    val disp = config.displayFont.toFontFamily()
    val body = PikaComicTokens.BodyFont
    return Typography(
        displayLarge = TextStyle(fontFamily = disp, fontWeight = FontWeight.Black, fontSize = 35.sp, lineHeight = 39.sp, letterSpacing = (-0.8).sp),
        displayMedium = TextStyle(fontFamily = disp, fontWeight = FontWeight.Black, fontSize = 27.sp, lineHeight = 31.sp, letterSpacing = (-0.5).sp),
        displaySmall = TextStyle(fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, lineHeight = 25.sp),
        headlineLarge = TextStyle(fontFamily = disp, fontWeight = FontWeight.Black, fontSize = 23.sp, lineHeight = 27.sp),
        headlineMedium = TextStyle(fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, lineHeight = 23.sp),
        headlineSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.ExtraBold, fontSize = 17.5.sp, lineHeight = 22.sp),
        titleLarge = TextStyle(fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp),
        titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp),
        titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, lineHeight = 18.sp, letterSpacing = 0.4.sp),
        labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
        labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.6.sp),
    )
}

/** Crisp editorial panel shapes driven by border irregularity token. */
fun comicShapes(config: ComicUniverseConfig = ComicUniverseConfig.Default): Shapes {
    val cut = ((1f - config.borderIrregularity * 0.45f)).coerceIn(0.55f, 1f)
    return Shapes(
        extraSmall = RoundedCornerShape((3f * cut).dp),
        small = RoundedCornerShape((6f * cut).dp),
        medium = RoundedCornerShape((8f * cut).dp),
        large = RoundedCornerShape((10f * cut).dp),
        extraLarge = RoundedCornerShape((14f * cut).dp),
    )
}

/** Crisp, slightly squared comic-panel shapes (default fallback). */
val PikaComicShapes = comicShapes()

/** Convenience helper returning the active accent ARGB or preset default. */
fun ComicUniverseConfig.effectiveAccent(): Color =
    if (customAccentArgb != 0) Color(customAccentArgb) else preset.accent
