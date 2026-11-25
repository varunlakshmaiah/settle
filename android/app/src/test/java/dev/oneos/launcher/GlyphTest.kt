package dev.oneos.launcher

import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.ToneLock
import dev.oneos.launcher.ui.GRID
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.theme.themeFor
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** TH-13 */
class GlyphTest {

    @Test fun `every icon is a path that can be drawn`() = Glyph.entries.forEach { glyph ->
        val nodes = PathParser().parsePathString(glyph.d).toNodes()
        assertTrue(glyph.name, nodes.size > 1)
        // A path that starts relative would start wherever the one before it ended.
        assertTrue(glyph.name, nodes.first() is PathNode.MoveTo)
    }

    @Test fun `every icon starts its lines on the grid`() = Glyph.entries.forEach { glyph ->
        PathParser().parsePathString(glyph.d).toNodes().filterIsInstance<PathNode.MoveTo>().forEach {
            assertTrue(glyph.name, it.x in 0f..GRID && it.y in 0f..GRID)
        }
    }

    @Test fun `no two icons are the same drawing`() = assertEquals(Glyph.entries.size, Glyph.entries.map { it.d }.distinct().size)

    @Test fun `every theme draws its icons its own way, and can be seen`() {
        val noon = LocalDateTime.of(2026, 11, 25, 12, 0)
        ThemeName.entries.forEach {
            val icon = themeFor(it, ToneLock.FollowTime, noon).shape.icon
            assertTrue(it.name, icon.weight in 1.5f..2.8f)
        }
    }
}
