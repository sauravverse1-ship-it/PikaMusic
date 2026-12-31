package com.nexamusic.music.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDecorationThemeTest {

    @Test
    fun `default theme returns null paletteSpec to preserve original liquid glass`() {
        assertNull(AppDecorationTheme.DEFAULT.paletteSpec(darkTheme = true))
        assertNull(AppDecorationTheme.DEFAULT.paletteSpec(darkTheme = false))
        assertNull(AppDecorationTheme.DEFAULT.paletteSpec(darkTheme = true, pureBlack = true))
    }

    @Test
    fun `all non-default decoration themes provide non-null specs with readable contrast`() {
        val nonDefault = AppDecorationTheme.entries.filter { it != AppDecorationTheme.DEFAULT }
        assertEquals(19, nonDefault.size)

        nonDefault.forEach { theme ->
            listOf(true, false).forEach { dark ->
                val spec = theme.paletteSpec(
                    darkTheme = dark,
                    pureBlack = false,
                    paperLightMode = !dark,
                    fallbackAccent = DefaultThemeColor,
                )
                assertNotNull("Expected paletteSpec for $theme (dark=$dark)", spec)
                spec!!

                val bgLum = spec.background.luminance()
                val textLum = spec.primaryText.luminance()
                val contrastRatio = (maxOf(bgLum, textLum) + 0.05f) / (minOf(bgLum, textLum) + 0.05f)
                assertTrue(
                    "Low contrast ratio ($contrastRatio) for $theme (isDark=${spec.isDark})",
                    contrastRatio >= 4.5f,
                )
            }
        }
    }

    @Test
    fun `pinterest paper theme toggles cleanly between warm ivory light and kraft dark cardstock`() {
        val ivoryPaper = AppDecorationTheme.PINTEREST_PAPER.paletteSpec(
            darkTheme = true,
            pureBlack = true,
            paperLightMode = true,
        )!!
        assertFalse(ivoryPaper.isDark)
        assertTrue(ivoryPaper.usesPaperSurface)
        assertTrue(ivoryPaper.background.luminance() > 0.85f)
        assertEquals(Color(0xFFE60023), ivoryPaper.accentColor)

        val kraftPaper = AppDecorationTheme.PINTEREST_PAPER.paletteSpec(
            darkTheme = false,
            pureBlack = true,
            paperLightMode = false,
        )!!
        assertTrue(kraftPaper.isDark)
        assertTrue(kraftPaper.usesPaperSurface)
        assertTrue(kraftPaper.background.luminance() < 0.05f)
        // Kraft paper keeps warm sepia cardstock instead of stark OLED black even when pureBlack=true.
        assertFalse(kraftPaper.background == Color.Black)
    }

    @Test
    fun `seasonal themes preserve distinct accents and pureBlack only flattens non-paper dark themes`() {
        val winterDark = AppDecorationTheme.COLD_WINTER.paletteSpec(darkTheme = true, pureBlack = true)!!
        assertEquals(Color.Black, winterDark.background)
        assertFalse(winterDark.usesPaperSurface)

        val christmasDark = AppDecorationTheme.CHRISTMAS.paletteSpec(darkTheme = true, pureBlack = false)!!
        assertTrue(christmasDark.isDark)
        assertEquals(Color(0xFFE11D48), christmasDark.accentColor)

        val christmasScheme = darkColorScheme().applyDecorationSpec(christmasDark, pureBlack = false)
        assertEquals(christmasDark.background, christmasScheme.background)
        assertEquals(christmasDark.accentColor, christmasScheme.primary)
        assertEquals(christmasDark.primaryText, christmasScheme.onBackground)

        val paperIos = AppDecorationTheme.PINTEREST_PAPER.paletteSpec(darkTheme = false, paperLightMode = true)!!.toIosColors()
        assertFalse(paperIos.isDark)
        assertEquals(Color(0xFFE60023), paperIos.accent)

        val lightScheme = lightColorScheme().applyDecorationSpec(
            AppDecorationTheme.PINTEREST_PAPER.paletteSpec(darkTheme = false, paperLightMode = true)!!,
            pureBlack = false,
        )
        assertEquals(Color(0xFFF6F1E7), lightScheme.background)
    }

    @Test
    fun `paper stamp swatches remain deterministic and legible against paper ink`() {
        val lightSpec = AppDecorationTheme.PINTEREST_PAPER.paletteSpec(darkTheme = false, paperLightMode = true)!!
        val darkSpec = AppDecorationTheme.PINTEREST_PAPER.paletteSpec(darkTheme = true, paperLightMode = false)!!

        listOf("Appearance", "Playback & Audio", "Player & Lyrics", "Library & Content", "Local-only mode").forEach { key ->
            val lightFill = PaperTokens.stampFillFor(key, isDark = false)
            assertEquals(lightFill, PaperTokens.stampFillFor(key, isDark = false))
            val lightContrast = (maxOf(lightFill.luminance(), lightSpec.primaryText.luminance()) + 0.05f) /
                (minOf(lightFill.luminance(), lightSpec.primaryText.luminance()) + 0.05f)
            assertTrue("Expected readable ink contrast on light stamp for $key ($lightContrast)", lightContrast >= 4.5f)

            val darkFill = PaperTokens.stampFillFor(key, isDark = true)
            assertEquals(darkFill, PaperTokens.stampFillFor(key, isDark = true))
            val darkContrast = (maxOf(darkFill.luminance(), darkSpec.primaryText.luminance()) + 0.05f) /
                (minOf(darkFill.luminance(), darkSpec.primaryText.luminance()) + 0.05f)
            assertTrue("Expected readable ink contrast on dark stamp for $key ($darkContrast)", darkContrast >= 4.5f)
        }
    }

    @Test
    fun `all non-default themes have distinct background or accent identity`() {
        val signatures = AppDecorationTheme.entries
            .filter { it != AppDecorationTheme.DEFAULT }
            .map { theme ->
                val spec = theme.paletteSpec(darkTheme = true, paperLightMode = true)!!
                spec.background to spec.accentColor
            }
            .toSet()
        assertEquals(19, signatures.size)
    }

    @Test
    fun `bmw m edition theme exposes dark carbon motorsport palette`() {
        val bmw = AppDecorationTheme.BMW_M_EDITION.paletteSpec(darkTheme = true, pureBlack = false)!!
        assertTrue(bmw.isDark)
        assertFalse(bmw.usesPaperSurface)
        assertEquals(Color(0xFF1C69D4), bmw.accentColor)
        assertEquals(Color(0xFFE7222E), bmw.particleSecondary)
    }

    @Test
    fun `neo paper theme and audio pipeline verdict behave as expected`() {
        val neoLight = AppDecorationTheme.NEO_PAPER.paletteSpec(darkTheme = false, paperLightMode = true)!!
        assertFalse(neoLight.isDark)
        assertTrue(neoLight.usesPaperSurface)
        assertEquals(Color(0xFFF5F0E6), neoLight.background)
        assertEquals(Color(0xFF171717), neoLight.borderColor)

        val neoDark = AppDecorationTheme.NEO_PAPER.paletteSpec(darkTheme = true, paperLightMode = false)!!
        assertTrue(neoDark.isDark)
        assertTrue(neoDark.usesPaperSurface)
        assertEquals(Color(0xFFF5D547), neoDark.accentColor)

        val (bpExact, _) = com.nexamusic.music.ui.screens.settings.computeBitExactVerdict(
            bitPerfectEnabled = true,
            audioEffectStyle = "EIGHT_D",
            spatialAudio = true,
            vocalSuppression = 0.5f,
        )
        assertTrue(bpExact)

        val (dspExact, dspText) = com.nexamusic.music.ui.screens.settings.computeBitExactVerdict(
            bitPerfectEnabled = false,
            audioEffectStyle = "SLOWED_REVERB",
            spatialAudio = false,
            vocalSuppression = 0f,
        )
        assertFalse(dspExact)
        assertTrue(dspText.contains("SLOWED_REVERB"))
    }

    @Test
    fun `decoration intensity and paper texture enums provide ordered pacing presets`() {
        assertEquals(3, PaperTextureStyle.entries.size)
        assertEquals(3, DecorationIntensity.entries.size)
        assertTrue(DecorationIntensity.SUBTLE.opacityScale < DecorationIntensity.BALANCED.opacityScale)
        assertTrue(DecorationIntensity.BALANCED.opacityScale < DecorationIntensity.RICH.opacityScale)
        assertTrue(DecorationIntensity.SUBTLE.minFrameNanos >= DecorationIntensity.BALANCED.minFrameNanos)
    }
}
