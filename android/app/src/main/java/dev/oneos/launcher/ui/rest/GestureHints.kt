package dev.oneos.launcher.ui.rest

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import dev.oneos.launcher.data.App
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.Perforation
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.theme.GestureHint
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Slab
import dev.oneos.launcher.ui.theme.Text

/** One direction of the hint: its label, the arrow for the swipe, where it leads, its TalkBack action, and the swipe's name. */
internal class HintEntry(val label: Int, val open: Int, val glyph: Glyph, val destination: Destination, val swipe: Int)

/** G-9: the directions the user gave an app, and that app. The hint names the app instead of the screen. */
val LocalSwipeApps = staticCompositionLocalOf<Map<Destination, App>> { emptyMap() }

/** G-9: the directions the user gave the Widgets screen. The hint names it instead of the screen. */
val LocalSwipeWidgets = staticCompositionLocalOf<Set<Destination>> { emptySet() }

@Composable
private fun HintEntry.name(): String =
    if (destination in LocalSwipeWidgets.current) stringResource(R.string.widgets_title)
    else LocalSwipeApps.current[destination]?.name ?: stringResource(label)

/** In the order they read along the bottom: left, up, down, right. The same in every theme. */
internal val hintEntries = listOf(
    HintEntry(R.string.destination_camera, R.string.open_camera, Glyph.Left, Destination.Camera, R.string.swipe_left),
    HintEntry(R.string.destination_type, R.string.open_type, Glyph.Up, Destination.Type, R.string.swipe_up),
    HintEntry(R.string.destination_waiting, R.string.open_waiting, Glyph.Down, Destination.Waiting, R.string.swipe_down),
    HintEntry(R.string.destination_people, R.string.open_people, Glyph.Right, Destination.People, R.string.swipe_right),
)

/** R-4: names the four directions, in the form the theme defines. Each label is also a button (N-5). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GestureHintView(onGo: (Destination) -> Unit) {
    val theme = OneTheme.current
    val (camera, type, waiting, people) = hintEntries
    when (theme.variants.gestureHint) {
        // One line where it fits. With the system font size raised it wraps to two, and no label breaks.
        GestureHint.Line -> FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            hintEntries.forEach { InlineHint(it, theme.colors.muted, onGo) }
        }

        // Four labels around an empty centre.
        GestureHint.Compass -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            StackedHint(type, theme.colors.muted, onGo, Modifier.width(96.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                InlineHint(camera, theme.colors.muted, onGo)
                InlineHint(people, theme.colors.muted, onGo)
            }
            StackedHint(waiting, theme.colors.muted, onGo, Modifier.width(96.dp), glyphFirst = false)
        }

        // Four outlined cells in a row.
        GestureHint.Grid -> Row(Modifier.fillMaxWidth().border(theme.shape.rule, theme.colors.line)) {
            hintEntries.forEach { entry ->
                StackedHint(
                    entry, theme.colors.muted, onGo,
                    Modifier.weight(1f).border(theme.shape.rule / 2, theme.colors.line).padding(vertical = 6.dp),
                )
            }
        }

        // One line of labels above nothing, under a rule.
        GestureHint.RuledLine -> Column(Modifier.fillMaxWidth()) {
            Rule()
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                hintEntries.forEach { InlineHint(it, theme.colors.ink, onGo) }
            }
        }

        // Four ticket stubs in one outlined strip, divided by perforations.
        GestureHint.Stubs -> Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).border(theme.shape.rule, theme.colors.line),
        ) {
            hintEntries.forEachIndexed { index, entry ->
                if (index > 0) Perforation(Modifier.fillMaxHeight())
                StackedHint(entry, theme.colors.ink, onGo, Modifier.weight(1f).padding(vertical = 8.dp))
            }
        }

        // Four coordinate cells, W / N / S / E, with the destination names kept in words.
        GestureHint.Coordinates -> Column(Modifier.fillMaxWidth()) {
            Rule()
            Row(Modifier.fillMaxWidth()) {
                hintEntries.forEach { entry ->
                    CoordinateHint(entry, Modifier.weight(1f), onGo)
                }
            }
            Rule()
        }

        // Four tiles, each a slab of the theme's palette, the last on the plain surface.
        GestureHint.Tiles -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val plain = Slab(theme.colors.surface, theme.colors.ink)
            hintEntries.forEachIndexed { index, entry ->
                val slab = if (index < 3) theme.colors.slabs.getOrNull(index) ?: plain else plain
                StackedHint(
                    entry, slab.text, onGo,
                    Modifier.weight(1f).height(88.dp).clip(theme.shape.container).background(slab.fill),
                )
            }
        }
    }
}

/** Schematic's compass coordinate above the destination's full name. */
@Composable
private fun CoordinateHint(entry: HintEntry, modifier: Modifier, onGo: (Destination) -> Unit) {
    val theme = OneTheme.current
    val coordinate = when (entry.destination) {
        Destination.Camera -> R.string.schematic_west
        Destination.Type -> R.string.schematic_north
        Destination.Waiting -> R.string.schematic_south
        Destination.People -> R.string.schematic_east
        Destination.Rest -> R.string.schematic_north
    }
    Column(
        modifier.clickable(role = Role.Button) { onGo(entry.destination) }.heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(coordinate), style = theme.type.label, color = theme.colors.accent, maxLines = 1)
        BasicText(
            entry.name(),
            style = theme.type.label.copy(color = theme.colors.muted),
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(minFontSize = theme.type.label.fontSize * 0.5f, maxFontSize = theme.type.label.fontSize),
        )
    }
}

/** Arrow and label side by side. The arrow sits on the side it points to. */
@Composable
private fun InlineHint(entry: HintEntry, color: Color, onGo: (Destination) -> Unit) {
    val glyphLast = entry.glyph == Glyph.Right
    Row(
        Modifier.clickable(role = Role.Button) { onGo(entry.destination) }.heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!glyphLast) Glyph(entry.glyph, color)
        Text(entry.name(), style = OneTheme.current.type.label, color = color, maxLines = 1)
        if (glyphLast) Glyph(entry.glyph, color)
    }
}

/** Arrow above (or below) the label. */
@Composable
private fun StackedHint(
    entry: HintEntry,
    color: Color,
    onGo: (Destination) -> Unit,
    modifier: Modifier = Modifier,
    glyphFirst: Boolean = true,
) {
    // The side padding keeps a shrunk label off the cell's border and out of a tile's rounded corners.
    Box(modifier.clickable(role = Role.Button) { onGo(entry.destination) }.heightIn(min = 48.dp).padding(horizontal = 6.dp), Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (glyphFirst) Glyph(entry.glyph, color)
            // Shrinks to fit its cell, so a raised font size never cuts a destination's name short.
            val label = OneTheme.current.type.label
            BasicText(
                entry.name(),
                style = label.copy(color = color),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = label.fontSize * 0.5f, maxFontSize = label.fontSize),
            )
            if (!glyphFirst) Glyph(entry.glyph, color)
        }
    }
}
