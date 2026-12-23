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
    CLASSIC("Classic"),
    GLASS("Glass"),
    ANIME("Anime"),
    THEMED("Paper & Seasonal"),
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
    // Classic
    CLASSIC("pika_classic", ".LauncherWhite", AppIconCategory.CLASSIC, R.drawable.ic_pika_bg_pika_classic, R.drawable.ic_pika_fg_pika_classic, R.string.app_icon_classic),
    BLACK("black", ".LauncherBlack", AppIconCategory.CLASSIC, R.drawable.ic_pika_bg_black, R.drawable.ic_pika_fg_black, R.string.app_icon_black),
    WHITE_MIN("white_min", ".LauncherWhiteMin", AppIconCategory.CLASSIC, R.drawable.ic_pika_bg_white_min, R.drawable.ic_pika_fg_white_min, R.string.app_icon_white),
    PURPLE("purple", ".LauncherPurple", AppIconCategory.CLASSIC, R.drawable.ic_pika_bg_purple, R.drawable.ic_pika_fg_purple, R.string.app_icon_purple),

    // Glass
    GLASS_FROST("glass_frost", ".LauncherGlassFrost", AppIconCategory.GLASS, R.drawable.ic_pika_bg_glass_frost, R.drawable.ic_pika_fg_glass_frost, R.string.app_icon_glass_frost),
    GLASS_DARK("glass_dark", ".LauncherGlassDark", AppIconCategory.GLASS, R.drawable.ic_pika_bg_glass_dark, R.drawable.ic_pika_fg_glass_dark, R.string.app_icon_glass_dark),
    GLASS_PRISM("glass_prism", ".LauncherGlassPrism", AppIconCategory.GLASS, R.drawable.ic_pika_bg_glass_prism, R.drawable.ic_pika_fg_glass_prism, R.string.app_icon_glass_prism),

    // Anime
    ANIME_REZERO("anime_rezero", ".LauncherAnimeRezero", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_rezero, R.drawable.ic_pika_fg_anime_rezero, R.string.app_icon_anime_rezero),
    ANIME_SLAYER("anime_slayer", ".LauncherAnimeSlayer", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_slayer, R.drawable.ic_pika_fg_anime_slayer, R.string.app_icon_anime_slayer),
    ANIME_SAKURA("anime_sakura", ".LauncherAnimeSakura", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_sakura, R.drawable.ic_pika_fg_anime_sakura, R.string.app_icon_anime_sakura),
    ANIME_CYBER("anime_cyber", ".LauncherAnimeCyber", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_cyber, R.drawable.ic_pika_fg_anime_cyber, R.string.app_icon_anime_cyber),
    ANIME_BLUE_FLAME("anime_blue_flame", ".LauncherAnimeBlueFlame", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_blue_flame, R.drawable.ic_pika_fg_anime_blue_flame, R.string.app_icon_anime_blue_flame),
    ANIME_CRIMSON_MOON("anime_crimson_moon", ".LauncherAnimeCrimsonMoon", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_crimson_moon, R.drawable.ic_pika_fg_anime_crimson_moon, R.string.app_icon_anime_crimson_moon),
    ANIME_VOID("anime_void", ".LauncherAnimeVoid", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_void, R.drawable.ic_pika_fg_anime_void, R.string.app_icon_anime_void),
    ANIME_THUNDER("anime_thunder", ".LauncherAnimeThunder", AppIconCategory.ANIME, R.drawable.ic_pika_bg_anime_thunder, R.drawable.ic_pika_fg_anime_thunder, R.string.app_icon_anime_thunder),

    // Paper & Seasonal
    PAPER_ZINE("paper_zine", ".LauncherPaperZine", AppIconCategory.THEMED, R.drawable.ic_pika_bg_paper_zine, R.drawable.ic_pika_fg_paper_zine, R.string.app_icon_paper_zine),
    PAPER_IVORY("paper_ivory", ".LauncherPaperIvory", AppIconCategory.THEMED, R.drawable.ic_pika_bg_paper_ivory, R.drawable.ic_pika_fg_paper_ivory, R.string.app_icon_paper_ivory),
    CHRISTMAS("christmas", ".LauncherChristmas", AppIconCategory.THEMED, R.drawable.ic_pika_bg_christmas, R.drawable.ic_pika_fg_christmas, R.string.app_icon_christmas),
    EMERALD("emerald", ".LauncherEmerald", AppIconCategory.THEMED, R.drawable.ic_pika_bg_emerald, R.drawable.ic_pika_fg_emerald, R.string.app_icon_emerald),
    GOLD("gold", ".LauncherGold", AppIconCategory.THEMED, R.drawable.ic_pika_bg_gold, R.drawable.ic_pika_fg_gold, R.string.app_icon_gold),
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
        )

        fun fromId(id: String?): AppIcon =
            entries.firstOrNull { it.id == id }
                ?: when (id) {
                    "white" -> CLASSIC
                    "violet" -> PURPLE
                    "midnight" -> BLACK
                    "rose" -> ANIME_SAKURA
                    "copper" -> GOLD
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
