/**
 * Pika Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.nexamusic.music.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.nexamusic.music.R
import com.nexamusic.music.WelcomeActivity

enum class AppIconCategory(val title: String) {
    SIGNATURE("Signature"),
    LIGHT("Frost & Bloom"),
    DARK("Cosmic & Deep"),
}

/**
 * Launcher icon aliases; exactly one is enabled at a time and the selection is mirrored in DataStore.
 * Both [bgRes] and [fgRes] match the adaptive-icon mipmap layers 1:1 so picker previews are exact.
 */
enum class AppIcon(
    val id: String,
    val alias: String,
    val category: AppIconCategory,
    @DrawableRes val bgRes: Int,
    @DrawableRes val fgRes: Int,
    @StringRes val labelRes: Int,
) {
    // Signature (Default: Crimson Liquid Glass)
    CLASSIC("crimson_default", ".LauncherWhite", AppIconCategory.SIGNATURE, R.drawable.ic_pika_bg_crimson_default, R.drawable.ic_pika_fg_crimson_default, R.string.app_icon_classic),
    RUBY_LIQUID("ruby_liquid", ".LauncherBlack", AppIconCategory.SIGNATURE, R.drawable.ic_pika_bg_ruby_liquid, R.drawable.ic_pika_fg_ruby_liquid, R.string.app_icon_ruby_liquid),
    CRIMSON_CLOUD("crimson_cloud", ".LauncherAnimeSlayer", AppIconCategory.SIGNATURE, R.drawable.ic_pika_bg_crimson_cloud, R.drawable.ic_pika_fg_crimson_cloud, R.string.app_icon_crimson_cloud),
    AMBER_FLAME("amber_flame", ".LauncherGold", AppIconCategory.SIGNATURE, R.drawable.ic_pika_bg_amber_flame, R.drawable.ic_pika_fg_amber_flame, R.string.app_icon_amber_flame),

    // Frost & Bloom
    SILVER_FROST("silver_frost", ".LauncherWhiteMin", AppIconCategory.LIGHT, R.drawable.ic_pika_bg_silver_frost, R.drawable.ic_pika_fg_silver_frost, R.string.app_icon_silver_frost),
    JADE_MINT("jade_mint", ".LauncherEmerald", AppIconCategory.LIGHT, R.drawable.ic_pika_bg_jade_mint, R.drawable.ic_pika_fg_jade_mint, R.string.app_icon_jade_mint),
    LILAC_BLOSSOM("lilac_blossom", ".LauncherGlassFrost", AppIconCategory.LIGHT, R.drawable.ic_pika_bg_lilac_blossom, R.drawable.ic_pika_fg_lilac_blossom, R.string.app_icon_lilac_blossom),
    SAKURA_CRYSTAL("sakura_crystal", ".LauncherAnimeSakura", AppIconCategory.LIGHT, R.drawable.ic_pika_bg_sakura_crystal, R.drawable.ic_pika_fg_sakura_crystal, R.string.app_icon_sakura_crystal),
    ROSE_CLOUD("rose_cloud", ".LauncherAnimeCrimsonMoon", AppIconCategory.LIGHT, R.drawable.ic_pika_bg_rose_cloud, R.drawable.ic_pika_fg_rose_cloud, R.string.app_icon_rose_cloud),

    // Cosmic & Deep
    OCEAN_TEAL("ocean_teal", ".LauncherGlassDark", AppIconCategory.DARK, R.drawable.ic_pika_bg_ocean_teal, R.drawable.ic_pika_fg_ocean_teal, R.string.app_icon_ocean_teal),
    MIDNIGHT_STARLIGHT("midnight_starlight", ".LauncherAnimeVoid", AppIconCategory.DARK, R.drawable.ic_pika_bg_midnight_starlight, R.drawable.ic_pika_fg_midnight_starlight, R.string.app_icon_midnight_starlight),
    AMETHYST_NEBULA("amethyst_nebula", ".LauncherPurple", AppIconCategory.DARK, R.drawable.ic_pika_bg_amethyst_nebula, R.drawable.ic_pika_fg_amethyst_nebula, R.string.app_icon_amethyst_nebula),
    OBSIDIAN_VIOLET("obsidian_violet", ".LauncherGlassPrism", AppIconCategory.DARK, R.drawable.ic_pika_bg_obsidian_violet, R.drawable.ic_pika_fg_obsidian_violet, R.string.app_icon_obsidian_violet),
    ;

    companion object {
        val DEFAULT = CLASSIC

        /** Legacy aliases kept disabled in manifest so upgrading users never lose a launcher slot. */
        private val LEGACY_ALIASES = listOf(
            ".LauncherAzure",
            ".LauncherSky",
            ".LauncherTeal",
            ".LauncherSlate",
            ".LauncherSilver",
            ".LauncherPeriwinkle",
            ".LauncherViolet",
            ".LauncherMidnight",
            ".LauncherMauve",
            ".LauncherRose",
            ".LauncherCopper",
            ".LauncherRust",
            ".LauncherAnimeRezero",
            ".LauncherAnimeCyber",
            ".LauncherAnimeBlueFlame",
            ".LauncherAnimeThunder",
            ".LauncherPaperZine",
            ".LauncherPaperIvory",
            ".LauncherChristmas",
        )

        fun fromId(id: String?): AppIcon =
            entries.firstOrNull { it.id == id }
                ?: when (id) {
                    "pika_classic", "white" -> CLASSIC
                    "black", "anime_crimson_moon" -> RUBY_LIQUID
                    "gold", "copper" -> AMBER_FLAME
                    "white_min", "glass_frost" -> SILVER_FROST
                    "emerald" -> JADE_MINT
                    "purple", "violet" -> AMETHYST_NEBULA
                    "glass_prism" -> OBSIDIAN_VIOLET
                    "glass_dark", "anime_blue_flame" -> OCEAN_TEAL
                    "anime_void", "midnight" -> MIDNIGHT_STARLIGHT
                    "anime_sakura", "rose" -> SAKURA_CRYSTAL
                    else -> DEFAULT
                }

        /** Enables the new alias before disabling the old ones, keeping a launcher entry active. */
        fun apply(context: Context, icon: AppIcon) {
            val pm = context.packageManager
            val namespace = WelcomeActivity::class.java.name.substringBeforeLast('.')
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, namespace + icon.alias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            for (otherIcon in entries) {
                if (otherIcon == icon) continue
                pm.setComponentEnabledSetting(
                    ComponentName(context.packageName, namespace + otherIcon.alias),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
            for (legacy in LEGACY_ALIASES) {
                if (legacy == icon.alias) continue
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(context.packageName, namespace + legacy),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
        }
    }
}
