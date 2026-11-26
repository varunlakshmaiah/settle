package dev.oneos.launcher.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.oneos.launcher.data.ThemeName

/** Android's own palettes, taken from the wallpaper: two for colour and two near grey. */
enum class Palette { Accent1, Neutral1, Neutral2 }

/**
 * TH-14: the colour roles from the wallpaper's palettes, by shade (0 white, 1000 black). Android makes each shade the same
 * lightness whatever the colour, so these pairs keep TH-5's contrast for any wallpaper.
 */
fun wallpaperColours(shade: (Palette, Int) -> Color, dark: Boolean): OneColors = if (dark) OneColors(
    ground = shade(Palette.Neutral1, 900), surface = shade(Palette.Neutral1, 800), line = shade(Palette.Neutral2, 600),
    ink = shade(Palette.Neutral1, 50), muted = shade(Palette.Neutral2, 200),
    accent = shade(Palette.Accent1, 200), onAccent = shade(Palette.Accent1, 800), attention = Color(0xFFF2B8B5),
    action = shade(Palette.Accent1, 200),
) else OneColors(
    ground = shade(Palette.Neutral1, 10), surface = shade(Palette.Neutral2, 50), line = shade(Palette.Neutral2, 200),
    ink = shade(Palette.Neutral1, 900), muted = shade(Palette.Neutral2, 700),
    accent = shade(Palette.Accent1, 600), onAccent = shade(Palette.Accent1, 0), attention = Color(0xFFB3261E),
    action = shade(Palette.Accent1, 600),
)

/** Plain's type and shapes in the wallpaper's colours; Plain's own colours where Android has no palettes (before 12). */
fun colours(from: OneColors?): OneTheme = plain.copy(name = ThemeName.Colours, colors = from ?: plain.colors)

/** This phone's wallpaper colours, light or dark as Android is now, or null before Android 12. */
@Composable
fun phoneColours(): OneColors? {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) null else wallpaperColours({ palette, n -> Color(context.shade(palette, n)) }, dark)
}

private fun Context.shade(palette: Palette, n: Int): Int = getColor(
    when (palette) {
        Palette.Accent1 -> when (n) { 0 -> android.R.color.system_accent1_0; 200 -> android.R.color.system_accent1_200; 600 -> android.R.color.system_accent1_600; else -> android.R.color.system_accent1_800 }
        Palette.Neutral1 -> when (n) { 10 -> android.R.color.system_neutral1_10; 50 -> android.R.color.system_neutral1_50; 800 -> android.R.color.system_neutral1_800; else -> android.R.color.system_neutral1_900 }
        Palette.Neutral2 -> when (n) { 50 -> android.R.color.system_neutral2_50; 200 -> android.R.color.system_neutral2_200; 600 -> android.R.color.system_neutral2_600; else -> android.R.color.system_neutral2_700 }
    },
)
