package dev.oneos.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.ToneLock
import dev.oneos.launcher.ui.theme.SerifTone
import dev.oneos.launcher.ui.theme.blocks
import dev.oneos.launcher.ui.theme.bloom
import dev.oneos.launcher.ui.theme.clear
import dev.oneos.launcher.ui.theme.garden
import dev.oneos.launcher.ui.theme.classic
import dev.oneos.launcher.ui.theme.ink
import dev.oneos.launcher.ui.theme.mono
import dev.oneos.launcher.ui.theme.plain
import dev.oneos.launcher.ui.theme.serif
import dev.oneos.launcher.ui.theme.schematic
import dev.oneos.launcher.ui.theme.signal
import dev.oneos.launcher.ui.theme.slate
import dev.oneos.launcher.ui.theme.themeFor
import dev.oneos.launcher.ui.theme.ticket
import dev.oneos.launcher.ui.theme.Palette
import dev.oneos.launcher.ui.theme.colours
import dev.oneos.launcher.ui.theme.wallpaperColours
import java.time.LocalDateTime
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    private val themes = SerifTone.entries.associate { "Serif ${it.name}" to serif(it) } +
        mapOf("Classic" to classic, "Mono" to mono, "Ink" to ink, "Blocks" to blocks, "Ticket" to ticket, "Plain" to plain,
            "Garden" to garden, "Clear" to clear, "Bloom" to bloom, "Schematic" to schematic, "Slate" to slate, "Signal" to signal) +
        listOf(false, true).associate { dark -> "Wallpaper colours${if (dark) " dark" else ""}" to colours(wallpaperColours(::toneOf, dark)) }

    /**
     * TH-14: Android makes each shade of a wallpaper palette one lightness (L*), whatever its colour, and contrast depends
     * on lightness alone. So a grey of that lightness stands for any wallpaper.
     */
    private fun toneOf(palette: Palette, shade: Int): Color {
        val lightness = 100.0 - shade / 10.0
        val y = if (lightness > 8) Math.pow((lightness + 16) / 116, 3.0) else lightness / 903.3
        val srgb = if (y <= 0.0031308) 12.92 * y else 1.055 * Math.pow(y, 1 / 2.4) - 0.055
        return Color(srgb.toFloat(), srgb.toFloat(), srgb.toFloat())
    }

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    /** TH-5: text contrast of at least 4.5:1 in every theme and tone. */
    @Test fun textMeetsContrastInEveryTheme() {
        val failures = themes.flatMap { (name, theme) ->
            val c = theme.colors
            listOf(
                "ink on ground" to contrast(c.ink, c.ground),
                "ink on surface" to contrast(c.ink, c.surface),
                "muted on ground" to contrast(c.muted, c.ground),
                "muted on surface" to contrast(c.muted, c.surface),
                "onAccent on accent" to contrast(c.onAccent, c.accent),
                // Accent is also used for small labels straight on the ground.
                "accent on ground" to contrast(c.accent, c.ground),
                "attention on ground" to contrast(c.attention, c.ground),
                "attention on surface" to contrast(c.attention, c.surface),
                "action on ground" to contrast(c.action, c.ground),
                "figure on ground" to contrast(c.figure, c.ground),
            ).filter { it.second < 4.5f }.map { "$name: ${it.first} is ${it.second}" } +
                c.slabs.filter { contrast(it.text, it.fill) < 4.5f }.map { "$name: a slab's text on its fill" }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test fun everyThemeNameHasItsOwnTheme() {
        val noon = LocalDateTime.of(2026, 11, 11, 12, 0)
        ThemeName.entries.forEach { assertEquals(it, themeFor(it, ToneLock.FollowTime, noon).name) }
        assertEquals(serif(SerifTone.Day), themeFor(ThemeName.Serif, ToneLock.FollowTime, noon))
        assertEquals(serif(SerifTone.Night), themeFor(ThemeName.Serif, ToneLock.Night, noon))
    }

    @Test fun serifToneFollowsTheHoursInOpenDecision9() {
        assertEquals(SerifTone.Night, SerifTone.at(4))
        assertEquals(SerifTone.Dawn, SerifTone.at(5))
        assertEquals(SerifTone.Day, SerifTone.at(8))
        assertEquals(SerifTone.Dusk, SerifTone.at(17))
        assertEquals(SerifTone.Night, SerifTone.at(20))
        assertEquals(SerifTone.Night, SerifTone.at(0))
    }

    /** TH-3: no screen contains a colour, font, text size or corner radius of its own. */
    @Test fun screensTakeAllAppearanceFromTheTheme() {
        val literal = Regex(
            """\bColor\(|\bColor\.(?!Transparent|Unspecified)|FontFamily|Font\(|\bfontSize\s*=|\.sp\b|RoundedCornerShape|CircleShape""",
        )
        val ui = File("src/main/java/dev/oneos/launcher/ui")
        assertTrue("Run from the app module: ${ui.absolutePath} not found", ui.isDirectory)
        val offences = ui.walkTopDown()
            .filter { it.extension == "kt" && it.parentFile.name != "theme" }
            .flatMap { file ->
                file.readLines().mapIndexedNotNull { i, line ->
                    if (literal.containsMatchIn(line) && !line.trimStart().startsWith("import")) "${file.name}:${i + 1}: ${line.trim()}" else null
                }
            }.toList()
        assertTrue(offences.joinToString("\n"), offences.isEmpty())
    }
}
