package com.nexamusic.music.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.nexamusic.music.ui.ios.foundation.IosColors
import com.nexamusic.music.ui.ios.foundation.darkIosColors
import com.nexamusic.music.ui.ios.foundation.lightIosColors

/**
 * App-wide seasonal and visual decoration themes layered cleanly over Pika Music's
 * Liquid Glass and Cupertino/Material3 surface tokens.
 *
 * [DEFAULT] preserves the untouched Liquid Glass experience.
 */
enum class AppDecorationTheme(
    val displayName: String,
    val subtitle: String,
    val badge: String,
) {
    DEFAULT(
        displayName = "Default Liquid Glass",
        subtitle = "Original frosted glass & dynamic colors",
        badge = "GLASS",
    ),
    NEW_YEAR(
        displayName = "New Year 2027",
        subtitle = "Midnight obsidian, champagne gold & rising fireworks",
        badge = "2027",
    ),
    COLD_WINTER(
        displayName = "Cold Winter",
        subtitle = "Glacial ice blues, frost rims & falling snow",
        badge = "WINTER",
    ),
    CHRISTMAS(
        displayName = "Christmas",
        subtitle = "Pine evergreen, festive crimson, gold lights & snow",
        badge = "XMAS",
    ),
    PINTEREST_PAPER(
        displayName = "Pinterest Paper",
        subtitle = "Modern editorial cardstock, paper grain & ink borders",
        badge = "PAPER",
    ),
    NEO_PAPER(
        displayName = "Neo-Brutalist Paper",
        subtitle = "Cream cardstock, bold ink borders & 3D hard shadows",
        badge = "3D",
    ),
    SAKURA_SPRING(
        displayName = "Sakura Spring",
        subtitle = "Twilight plum, cherry blossom pink & drifting petals",
        badge = "BLOOM",
    ),
    REZERO_SPIRIT(
        displayName = "Silver Astral",
        subtitle = "Re:Zero-inspired clockwork circle, frost & violet mist",
        badge = "ANIME",
    ),
    REM_RAM(
        displayName = "Twin Maid Oni",
        subtitle = "Re:Zero Rem & Ram dual ice-blue & rose-pink magic",
        badge = "TWINS",
    ),
    SLAYER_BLADE(
        displayName = "Hinokami Blade",
        subtitle = "Haori trim, water & flame breathing slash & embers",
        badge = "BLADE",
    ),
    INFINITE_VOID(
        displayName = "Limitless Void",
        subtitle = "Gojo domain cosmic ring, warp rays & azure stardust",
        badge = "VOID",
    ),
    COMET_TWILIGHT(
        displayName = "Comet Twilight",
        subtitle = "Magic-hour dusk sky, shooting twin comet & stars",
        badge = "COMET",
    ),
    WINTER_CAROL(
        displayName = "Frosty Carol",
        subtitle = "Midnight spruce, champagne bulbs & crystal snow",
        badge = "FROST",
    ),
    DEATH_NOTE(
        displayName = "Shinigami Ledger",
        subtitle = "Death Note noir obsidian, crimson ink & falling ash",
        badge = "NOIR",
    ),
    ATTACK_ON_TITAN(
        displayName = "Survey Corps",
        subtitle = "Attack on Titan forest olive, brass wings & signal flares",
        badge = "SCOUT",
    ),
    GOLDEN_FESTIVE(
        displayName = "Golden Glow",
        subtitle = "Indigo night, warm marigold & floating lantern bokeh",
        badge = "GLOW",
    ),
    MONSOON_RAIN(
        displayName = "Monsoon Rain",
        subtitle = "Cool storm slate, aqua mist & soft rain streaks",
        badge = "RAIN",
    ),
    VINYL_LOFI(
        displayName = "Retro Vinyl",
        subtitle = "Warm espresso tones, analog amber & soft grain",
        badge = "LO-FI",
    ),
    BMW_M_EDITION(
        displayName = "BMW M Edition",
        subtitle = "Carbon cockpit, angel-eye halos, M-stripes & RPM HUD",
        badge = "M POWER",
    ),
    AMOLED_ONYX(
        displayName = "Midnight Onyx",
        subtitle = "Pure true-black canvas & crisp high-contrast ink",
        badge = "OLED",
    ),
}

@Immutable
data class DecorationPaletteSpec(
    val theme: AppDecorationTheme,
    val isDark: Boolean,
    val background: Color,
    val elevatedBackground: Color,
    val cardBackground: Color,
    val cardSecondaryBackground: Color,
    val borderColor: Color,
    val accentColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val tertiaryText: Color,
    val fillColor: Color,
    val glassTintColor: Color,
    val glassHighlightColor: Color,
    val topWashColor: Color,
    val usesPaperSurface: Boolean,
    val particlePrimary: Color,
    val particleSecondary: Color,
)

val LocalAppDecorationTheme = staticCompositionLocalOf { AppDecorationTheme.DEFAULT }
val LocalDecorationPaletteSpec = staticCompositionLocalOf<DecorationPaletteSpec?> { null }
val LocalThemeOverrideControls = staticCompositionLocalOf { true }
val LocalLowEndPerformanceMode = staticCompositionLocalOf { false }
val LocalPaperTextureStyle = staticCompositionLocalOf { PaperTextureStyle.DOT_GRID }
val LocalDecorationIntensity = staticCompositionLocalOf { DecorationIntensity.BALANCED }

/** Stationery canvas pattern used inside [AppDecorationTheme.PINTEREST_PAPER]. */
enum class PaperTextureStyle(val label: String) {
    DOT_GRID("Dot Grid"),
    RULED_LINES("Ruled"),
    BLANK_COTTON("Cotton"),
}

/** Visual density & pacing preset for ambient seasonal overlays (runs at native display VSync up to 120+ FPS). */
enum class DecorationIntensity(
    val label: String,
    val opacityScale: Float,
    val sizeScale: Float,
    val minFrameNanos: Long,
) {
    SUBTLE("Subtle", opacityScale = 0.62f, sizeScale = 0.88f, minFrameNanos = 0L), // native VSync (60-120 fps)
    BALANCED("Balanced", opacityScale = 1.0f, sizeScale = 1.0f, minFrameNanos = 0L), // native VSync (60-120 fps)
    RICH("Rich", opacityScale = 1.32f, sizeScale = 1.15f, minFrameNanos = 0L), // native VSync (60-120 fps)
}

fun AppDecorationTheme.paletteSpec(
    darkTheme: Boolean,
    pureBlack: Boolean = false,
    paperLightMode: Boolean = true,
    fallbackAccent: Color = DefaultThemeColor,
): DecorationPaletteSpec? {
    val spec = when (this) {
        AppDecorationTheme.DEFAULT -> return null
        AppDecorationTheme.COLD_WINTER -> if (darkTheme) {
            DecorationPaletteSpec(
                theme = this,
                isDark = true,
                background = Color(0xFF07131F),
                elevatedBackground = Color(0xFF0E1E2E),
                cardBackground = Color(0xFF13273A),
                cardSecondaryBackground = Color(0xFF19334B),
                borderColor = Color(0xFF3A6587),
                accentColor = Color(0xFF5CE1FF),
                primaryText = Color(0xFFF0F8FF),
                secondaryText = Color(0xFFA9CBE3),
                tertiaryText = Color(0xFF6B93B2),
                fillColor = Color(0xFF21425E),
                glassTintColor = Color(0xFF11293E),
                glassHighlightColor = Color(0xFFBBEAFF),
                topWashColor = Color(0xFF38BDF8),
                usesPaperSurface = false,
                particlePrimary = Color(0xFFF0FAFF),
                particleSecondary = Color(0xFF93E2FF),
            )
        } else {
            DecorationPaletteSpec(
                theme = this,
                isDark = false,
                background = Color(0xFFECF6FD),
                elevatedBackground = Color(0xFFF7FBFF),
                cardBackground = Color(0xFFFFFFFF),
                cardSecondaryBackground = Color(0xFFE0F0FA),
                borderColor = Color(0xFFB8DAF0),
                accentColor = Color(0xFF0284C7),
                primaryText = Color(0xFF0B2239),
                secondaryText = Color(0xFF3B607F),
                tertiaryText = Color(0xFF7395B0),
                fillColor = Color(0xFFD6EBF9),
                glassTintColor = Color(0xFFF0F9FF),
                glassHighlightColor = Color(0xFFFFFFFF),
                topWashColor = Color(0xFF7DD3FC),
                usesPaperSurface = false,
                particlePrimary = Color(0xFFFFFFFF),
                particleSecondary = Color(0xFFBAE6FD),
            )
        }
        AppDecorationTheme.NEW_YEAR -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF060711),
            elevatedBackground = Color(0xFF0D0F1E),
            cardBackground = Color(0xFF13162B),
            cardSecondaryBackground = Color(0xFF1B1F3A),
            borderColor = Color(0xFF5C4E2A),
            accentColor = Color(0xFFF5C542),
            primaryText = Color(0xFFFFFCF2),
            secondaryText = Color(0xFFE6D6A8),
            tertiaryText = Color(0xFF9C9175),
            fillColor = Color(0xFF232747),
            glassTintColor = Color(0xFF101326),
            glassHighlightColor = Color(0xFFFDE68A),
            topWashColor = Color(0xFFD97706),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFFDE68A),
            particleSecondary = Color(0xFFFB7185),
        )
        AppDecorationTheme.CHRISTMAS -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF081711),
            elevatedBackground = Color(0xFF0F241B),
            cardBackground = Color(0xFF142E23),
            cardSecondaryBackground = Color(0xFF1C3C2E),
            borderColor = Color(0xFF396950),
            accentColor = Color(0xFFE11D48),
            primaryText = Color(0xFFFFFBF4),
            secondaryText = Color(0xFFD7C8AC),
            tertiaryText = Color(0xFF8FB09D),
            fillColor = Color(0xFF234737),
            glassTintColor = Color(0xFF122B20),
            glassHighlightColor = Color(0xFFFBBF24),
            topWashColor = Color(0xFFDC2626),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFFFFAF0),
            particleSecondary = Color(0xFFFBBF24),
        )
        AppDecorationTheme.PINTEREST_PAPER -> if (paperLightMode) {
            DecorationPaletteSpec(
                theme = this,
                isDark = false,
                background = Color(0xFFF6F1E7),
                elevatedBackground = Color(0xFFFCF9F2),
                cardBackground = Color(0xFFFFFDF8),
                cardSecondaryBackground = Color(0xFFEDE5D6),
                borderColor = Color(0xFFD7CBB8),
                accentColor = Color(0xFFE60023),
                primaryText = Color(0xFF1A1816),
                secondaryText = Color(0xFF5A544B),
                tertiaryText = Color(0xFF8E8577),
                fillColor = Color(0xFFE5DCCB),
                glassTintColor = Color(0xFFFFFDF8),
                glassHighlightColor = Color(0xFFD7CBB8),
                topWashColor = Color(0xFFE60023),
                usesPaperSurface = true,
                particlePrimary = Color(0xFFE60023),
                particleSecondary = Color(0xFF9E8E78),
            )
        } else {
            DecorationPaletteSpec(
                theme = this,
                isDark = true,
                background = Color(0xFF191714),
                elevatedBackground = Color(0xFF221F1A),
                cardBackground = Color(0xFF29251F),
                cardSecondaryBackground = Color(0xFF342F28),
                borderColor = Color(0xFF4B4339),
                accentColor = Color(0xFFFF4D5E),
                primaryText = Color(0xFFF5EFE4),
                secondaryText = Color(0xFFC2B7A6),
                tertiaryText = Color(0xFF8A8071),
                fillColor = Color(0xFF3B352D),
                glassTintColor = Color(0xFF29251F),
                glassHighlightColor = Color(0xFF5C5245),
                topWashColor = Color(0xFFFF4D5E),
                usesPaperSurface = true,
                particlePrimary = Color(0xFFFF4D5E),
                particleSecondary = Color(0xFFC2B7A6),
            )
        }
        AppDecorationTheme.NEO_PAPER -> if (paperLightMode) {
            DecorationPaletteSpec(
                theme = this,
                isDark = false,
                background = Color(0xFFF5F0E6),
                elevatedBackground = Color(0xFFECE5D6),
                cardBackground = Color(0xFFFFFDF6),
                cardSecondaryBackground = Color(0xFFF5D547),
                borderColor = Color(0xFF171717),
                accentColor = Color(0xFF3155E7),
                primaryText = Color(0xFF171717),
                secondaryText = Color(0xFF55514A),
                tertiaryText = Color(0xFF7D776C),
                fillColor = Color(0xFFECE5D6),
                glassTintColor = Color(0xFFFFFDF6),
                glassHighlightColor = Color(0xFF171717),
                topWashColor = Color(0xFFF5D547),
                usesPaperSurface = true,
                particlePrimary = Color(0xFFF5D547),
                particleSecondary = Color(0xFFFF705F),
            )
        } else {
            DecorationPaletteSpec(
                theme = this,
                isDark = true,
                background = Color(0xFF151515),
                elevatedBackground = Color(0xFF1E1E1E),
                cardBackground = Color(0xFF222222),
                cardSecondaryBackground = Color(0xFF2B2B2B),
                borderColor = Color(0xFFF5F0E6),
                accentColor = Color(0xFFF5D547),
                primaryText = Color(0xFFFFF8E9),
                secondaryText = Color(0xFFC2BBAE),
                tertiaryText = Color(0xFF8C857A),
                fillColor = Color(0xFF2E2E2E),
                glassTintColor = Color(0xFF222222),
                glassHighlightColor = Color(0xFFF5F0E6),
                topWashColor = Color(0xFF6683FF),
                usesPaperSurface = true,
                particlePrimary = Color(0xFFF5D547),
                particleSecondary = Color(0xFF70C98B),
            )
        }
        AppDecorationTheme.SLAYER_BLADE -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF0B1114),
            elevatedBackground = Color(0xFF121C20),
            cardBackground = Color(0xFF172429),
            cardSecondaryBackground = Color(0xFF1F3036),
            borderColor = Color(0xFF10B981),
            accentColor = Color(0xFFFF6B2C),
            primaryText = Color(0xFFFFF7ED),
            secondaryText = Color(0xFF99F6E4),
            tertiaryText = Color(0xFF6BA8A0),
            fillColor = Color(0xFF233B40),
            glassTintColor = Color(0xFF132227),
            glassHighlightColor = Color(0xFFFDE047),
            topWashColor = Color(0xFFEA580C),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFFB923C),
            particleSecondary = Color(0xFF22D3EE),
        )
        AppDecorationTheme.REZERO_SPIRIT -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF0C0918),
            elevatedBackground = Color(0xFF141026),
            cardBackground = Color(0xFF1B1533),
            cardSecondaryBackground = Color(0xFF261E46),
            borderColor = Color(0xFF6D58A8),
            accentColor = Color(0xFFB388FF),
            primaryText = Color(0xFFF3F0FF),
            secondaryText = Color(0xFFC4B5FD),
            tertiaryText = Color(0xFF8B7CB8),
            fillColor = Color(0xFF312659),
            glassTintColor = Color(0xFF1A1430),
            glassHighlightColor = Color(0xFFE0E7FF),
            topWashColor = Color(0xFF9333EA),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFE0E7FF),
            particleSecondary = Color(0xFFC084FC),
        )
        AppDecorationTheme.REM_RAM -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF0A0B18),
            elevatedBackground = Color(0xFF131428),
            cardBackground = Color(0xFF191B34),
            cardSecondaryBackground = Color(0xFF242442),
            borderColor = Color(0xFF5272A8),
            accentColor = Color(0xFF38BDF8),
            primaryText = Color(0xFFF8FAFF),
            secondaryText = Color(0xFFFBCFE8),
            tertiaryText = Color(0xFF93C5FD),
            fillColor = Color(0xFF273154),
            glassTintColor = Color(0xFF161A33),
            glassHighlightColor = Color(0xFFF472B6),
            topWashColor = Color(0xFFEC4899),
            usesPaperSurface = false,
            particlePrimary = Color(0xFF7DD3FC),
            particleSecondary = Color(0xFFF472B6),
        )
        AppDecorationTheme.INFINITE_VOID -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF050610),
            elevatedBackground = Color(0xFF0C0E1E),
            cardBackground = Color(0xFF13162D),
            cardSecondaryBackground = Color(0xFF1B2040),
            borderColor = Color(0xFF3B4D91),
            accentColor = Color(0xFF60A5FA),
            primaryText = Color(0xFFF0F9FF),
            secondaryText = Color(0xFFBAE6FD),
            tertiaryText = Color(0xFF818CF8),
            fillColor = Color(0xFF212952),
            glassTintColor = Color(0xFF0E1228),
            glassHighlightColor = Color(0xFFA78BFA),
            topWashColor = Color(0xFF2563EB),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFE0F2FE),
            particleSecondary = Color(0xFF818CF8),
        )
        AppDecorationTheme.COMET_TWILIGHT -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF0F0B24),
            elevatedBackground = Color(0xFF191338),
            cardBackground = Color(0xFF221A4A),
            cardSecondaryBackground = Color(0xFF2E2361),
            borderColor = Color(0xFF7C4D8C),
            accentColor = Color(0xFFFB7185),
            primaryText = Color(0xFFFFF5F7),
            secondaryText = Color(0xFFE9D5FF),
            tertiaryText = Color(0xFF93C5FD),
            fillColor = Color(0xFF3B2C73),
            glassTintColor = Color(0xFF1D1540),
            glassHighlightColor = Color(0xFF67E8F9),
            topWashColor = Color(0xFFF43F5E),
            usesPaperSurface = false,
            particlePrimary = Color(0xFF67E8F9),
            particleSecondary = Color(0xFFFDA4AF),
        )
        AppDecorationTheme.WINTER_CAROL -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF07131E),
            elevatedBackground = Color(0xFF0D2030),
            cardBackground = Color(0xFF122B40),
            cardSecondaryBackground = Color(0xFF193954),
            borderColor = Color(0xFF477899),
            accentColor = Color(0xFFFDE68A),
            primaryText = Color(0xFFF8FAFC),
            secondaryText = Color(0xFFBAE6FD),
            tertiaryText = Color(0xFF94A3B8),
            fillColor = Color(0xFF214A6B),
            glassTintColor = Color(0xFF0F2538),
            glassHighlightColor = Color(0xFFE0F2FE),
            topWashColor = Color(0xFF0EA5E9),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFE0F2FE),
            particleSecondary = Color(0xFFFDE68A),
        )
        AppDecorationTheme.DEATH_NOTE -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF090708),
            elevatedBackground = Color(0xFF120D0F),
            cardBackground = Color(0xFF191215),
            cardSecondaryBackground = Color(0xFF24181C),
            borderColor = Color(0xFF6B222C),
            accentColor = Color(0xFFDC2626),
            primaryText = Color(0xFFF5F1EB),
            secondaryText = Color(0xFFD6B9BE),
            tertiaryText = Color(0xFF8C6E73),
            fillColor = Color(0xFF2D1B21),
            glassTintColor = Color(0xFF160E11),
            glassHighlightColor = Color(0xFFFCA5A5),
            topWashColor = Color(0xFF991B1B),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFDC2626),
            particleSecondary = Color(0xFFA8A29E),
        )
        AppDecorationTheme.ATTACK_ON_TITAN -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF0C100D),
            elevatedBackground = Color(0xFF141A15),
            cardBackground = Color(0xFF1B231D),
            cardSecondaryBackground = Color(0xFF253027),
            borderColor = Color(0xFF5A6B4F),
            accentColor = Color(0xFFD97706),
            primaryText = Color(0xFFF7F5ED),
            secondaryText = Color(0xFFD1D5C4),
            tertiaryText = Color(0xFF8C947C),
            fillColor = Color(0xFF2E3B31),
            glassTintColor = Color(0xFF161E18),
            glassHighlightColor = Color(0xFF9F1239),
            topWashColor = Color(0xFF3F6212),
            usesPaperSurface = false,
            particlePrimary = Color(0xFF86EFAC),
            particleSecondary = Color(0xFFFBBF24),
        )
        AppDecorationTheme.SAKURA_SPRING -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF170D16),
            elevatedBackground = Color(0xFF231321),
            cardBackground = Color(0xFF2C192A),
            cardSecondaryBackground = Color(0xFF392136),
            borderColor = Color(0xFF6B3E64),
            accentColor = Color(0xFFF472B6),
            primaryText = Color(0xFFFFF5FA),
            secondaryText = Color(0xFFE4BBD4),
            tertiaryText = Color(0xFFA77A97),
            fillColor = Color(0xFF442840),
            glassTintColor = Color(0xFF2A1627),
            glassHighlightColor = Color(0xFFFBCFE8),
            topWashColor = Color(0xFFEC4899),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFFBCFE8),
            particleSecondary = Color(0xFFF472B6),
        )
        AppDecorationTheme.GOLDEN_FESTIVE -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF0E0C1A),
            elevatedBackground = Color(0xFF171429),
            cardBackground = Color(0xFF201C36),
            cardSecondaryBackground = Color(0xFF2A2545),
            borderColor = Color(0xFF574A7A),
            accentColor = Color(0xFFF59E0B),
            primaryText = Color(0xFFFFFBEB),
            secondaryText = Color(0xFFE5CE9E),
            tertiaryText = Color(0xFF9F92B8),
            fillColor = Color(0xFF332D52),
            glassTintColor = Color(0xFF1B1830),
            glassHighlightColor = Color(0xFFFDE68A),
            topWashColor = Color(0xFFF59E0B),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFFDE68A),
            particleSecondary = Color(0xFFFB923C),
        )
        AppDecorationTheme.MONSOON_RAIN -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF081119),
            elevatedBackground = Color(0xFF0F1C27),
            cardBackground = Color(0xFF152634),
            cardSecondaryBackground = Color(0xFF1C3243),
            borderColor = Color(0xFF325973),
            accentColor = Color(0xFF2DD4BF),
            primaryText = Color(0xFFECFDFB),
            secondaryText = Color(0xFF99C7CE),
            tertiaryText = Color(0xFF5F8999),
            fillColor = Color(0xFF233E52),
            glassTintColor = Color(0xFF122331),
            glassHighlightColor = Color(0xFF99F6E4),
            topWashColor = Color(0xFF14B8A6),
            usesPaperSurface = false,
            particlePrimary = Color(0xFF99F6E4),
            particleSecondary = Color(0xFF60A5FA),
        )
        AppDecorationTheme.VINYL_LOFI -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF16110E),
            elevatedBackground = Color(0xFF211915),
            cardBackground = Color(0xFF2B201B),
            cardSecondaryBackground = Color(0xFF382A23),
            borderColor = Color(0xFF63493B),
            accentColor = Color(0xFFE87A3E),
            primaryText = Color(0xFFFAF1E6),
            secondaryText = Color(0xFFD4BEA9),
            tertiaryText = Color(0xFF947B68),
            fillColor = Color(0xFF42322A),
            glassTintColor = Color(0xFF251B16),
            glassHighlightColor = Color(0xFFFED7AA),
            topWashColor = Color(0xFFEA580C),
            usesPaperSurface = false,
            particlePrimary = Color(0xFFFDBA74),
            particleSecondary = Color(0xFFFDE68A),
        )
        AppDecorationTheme.BMW_M_EDITION -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color(0xFF080B11),
            elevatedBackground = Color(0xFF0E131D),
            cardBackground = Color(0xFF141A26),
            cardSecondaryBackground = Color(0xFF1C2535),
            borderColor = Color(0xFF2E3F5E),
            accentColor = Color(0xFF1C69D4),
            primaryText = Color(0xFFF4F7FC),
            secondaryText = Color(0xFFA6B7D4),
            tertiaryText = Color(0xFF647590),
            fillColor = Color(0xFF222F46),
            glassTintColor = Color(0xFF0F1624),
            glassHighlightColor = Color(0xFF7CB8FF),
            topWashColor = Color(0xFF1C69D4),
            usesPaperSurface = false,
            particlePrimary = Color(0xFF4EA3FF),
            particleSecondary = Color(0xFFE7222E),
        )
        AppDecorationTheme.AMOLED_ONYX -> DecorationPaletteSpec(
            theme = this,
            isDark = true,
            background = Color.Black,
            elevatedBackground = Color(0xFF0A0A0C),
            cardBackground = Color(0xFF121215),
            cardSecondaryBackground = Color(0xFF1A1A1F),
            borderColor = Color(0xFF2E2E36),
            accentColor = fallbackAccent,
            primaryText = Color.White,
            secondaryText = Color(0xFFB4B4BE),
            tertiaryText = Color(0xFF71717A),
            fillColor = Color(0xFF24242B),
            glassTintColor = Color(0xFF101014),
            glassHighlightColor = Color(0xFF52525B),
            topWashColor = Color.Transparent,
            usesPaperSurface = false,
            particlePrimary = Color.Transparent,
            particleSecondary = Color.Transparent,
        )
    }
    return if (pureBlack && spec.isDark && !spec.usesPaperSurface) {
        spec.copy(background = Color.Black)
    } else {
        spec
    }
}

fun DecorationPaletteSpec.toIosColors(): IosColors {
    val base = if (isDark) darkIosColors(accentColor) else lightIosColors(accentColor)
    return base.copy(
        isDark = isDark,
        label = primaryText,
        secondaryLabel = secondaryText,
        tertiaryLabel = tertiaryText,
        quaternaryLabel = tertiaryText.copy(alpha = 0.65f),
        placeholderText = tertiaryText,
        systemFill = fillColor,
        secondarySystemFill = fillColor.copy(alpha = 0.72f),
        tertiarySystemFill = fillColor.copy(alpha = 0.45f),
        quaternarySystemFill = fillColor.copy(alpha = 0.25f),
        separator = borderColor.copy(alpha = 0.55f),
        opaqueSeparator = borderColor,
        systemBackground = background,
        secondarySystemBackground = elevatedBackground,
        tertiarySystemBackground = cardBackground,
        systemGroupedBackground = background,
        secondarySystemGroupedBackground = cardBackground,
        tertiarySystemGroupedBackground = cardSecondaryBackground,
        accent = accentColor,
    )
}

fun ColorScheme.applyDecorationSpec(spec: DecorationPaletteSpec, pureBlack: Boolean): ColorScheme = copy(
    background = if (pureBlack && spec.isDark && !spec.usesPaperSurface) Color.Black else spec.background,
    surface = if (pureBlack && spec.isDark && !spec.usesPaperSurface) Color.Black else spec.background,
    surfaceContainerLowest = spec.background,
    surfaceContainerLow = spec.elevatedBackground,
    surfaceContainer = spec.cardBackground,
    surfaceContainerHigh = spec.cardBackground,
    surfaceContainerHighest = spec.cardSecondaryBackground,
    surfaceVariant = spec.cardSecondaryBackground,
    onBackground = spec.primaryText,
    onSurface = spec.primaryText,
    onSurfaceVariant = spec.secondaryText,
    primary = spec.accentColor,
    onPrimary = if (spec.isDark && spec.accentColor != Color(0xFF5CE1FF) && spec.accentColor != Color(0xFFF59E0B) && spec.accentColor != Color(0xFFF5C542) && spec.accentColor != Color(0xFF2DD4BF)) Color.White else Color.Black,
    primaryContainer = spec.cardSecondaryBackground,
    onPrimaryContainer = spec.primaryText,
    secondary = spec.accentColor,
    secondaryContainer = spec.cardSecondaryBackground,
    onSecondaryContainer = spec.secondaryText,
    outline = spec.borderColor,
    outlineVariant = spec.borderColor.copy(alpha = 0.65f),
)
