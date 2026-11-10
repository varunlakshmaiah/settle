package dev.oneos.launcher.ui.people

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.theme.FavouritesLayout
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Slab
import dev.oneos.launcher.ui.theme.Text
import dev.oneos.launcher.ui.themedSurface
import java.util.Locale

/** P-1: up to six favourite people, laid out as the active theme defines. A tap opens the person. */
@Composable
internal fun Favourites(
    people: List<Person>,
    photo: suspend (Person) -> ImageBitmap?,
    onOpen: (Person) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = OneTheme.current
    when (theme.variants.favourites) {
        // Round faces in two staggered rows.
        FavouritesLayout.StaggeredFaces -> BoxWithConstraints(modifier) {
            // Sizes from the mockup, largest for the first favourite, shrunk together on a narrow screen.
            // shortcut: size follows the favourite's place in the list. Open decision 8 (size by how often,
            // changing at most weekly) needs a stored weekly snapshot. Add it if the sizes feel arbitrary.
            val scale = (maxWidth / 356.dp).coerceAtMost(1f)
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(18.dp * scale), verticalAlignment = Alignment.Bottom) {
                    people.take(3).zip(listOf(128, 96, 76)).forEach { (person, size) ->
                        Face(person, size.dp * scale, photo) { onOpen(person) }
                    }
                }
                Row(
                    Modifier.padding(start = 20.dp * scale),
                    horizontalArrangement = Arrangement.spacedBy(18.dp * scale),
                    verticalAlignment = Alignment.Top,
                ) {
                    people.drop(3).zip(listOf(80, 104, 72)).forEach { (person, size) ->
                        Face(person, size.dp * scale, photo) { onOpen(person) }
                    }
                }
            }
        }

        // Six equal faces in three columns.
        FavouritesLayout.FaceGrid -> Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            people.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { person -> Face(person, 88.dp, photo) { onOpen(person) } }
                    repeat(3 - row.size) { Spacer(Modifier.width(88.dp)) }
                }
            }
        }

        // A numbered list, 01 to 06.
        FavouritesLayout.NumberedList -> Column(modifier) {
            people.forEachIndexed { index, person ->
                Rule()
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpen(person) }.heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(String.format(Locale.ROOT, "%02d", index + 1), style = theme.type.label, color = theme.colors.muted)
                    Text(person.name, style = theme.type.item, maxLines = 1)
                }
            }
            Rule()
        }

        // Two columns of outlined tiles with the name at the bottom.
        FavouritesLayout.Tiles -> TileGrid(people, modifier) { _, person, tile ->
            Box(tile.height(128.dp).themedSurface(theme.shape.container).clickable(role = Role.Button) { onOpen(person) }) {
                Text(person.name, Modifier.align(Alignment.BottomStart).padding(14.dp), style = theme.type.item, maxLines = 2)
            }
        }

        // Two columns of slabs. The first two take a colour from the palette. The colour means nothing by itself.
        FavouritesLayout.SlabTiles -> TileGrid(people, modifier) { index, person, tile ->
            val slab = listOf(2, 1).getOrNull(index)?.let { theme.colors.slabs.getOrNull(it) }
                ?: Slab(theme.colors.surface, theme.colors.ink)
            Box(
                tile.height(148.dp).clip(theme.shape.container).background(slab.fill)
                    .clickable(role = Role.Button) { onOpen(person) },
            ) {
                Text(
                    person.name.substringBefore(' '),
                    Modifier.align(Alignment.BottomStart).padding(20.dp),
                    style = theme.type.headline,
                    color = slab.text,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TileGrid(
    people: List<Person>,
    modifier: Modifier,
    tile: @Composable (index: Int, person: Person, modifier: Modifier) -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        people.chunked(2).forEachIndexed { rowIndex, row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEachIndexed { column, person -> tile(rowIndex * 2 + column, person, Modifier.weight(1f)) }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** P-10: the contact's photo when there is one, their initial otherwise, with their first name below. */
@Composable
private fun Face(person: Person, size: Dp, photo: suspend (Person) -> ImageBitmap?, onClick: () -> Unit) {
    val theme = OneTheme.current
    val picture by produceState<ImageBitmap?>(null, person) { value = photo(person) }
    Column(
        Modifier.width(size).clickable(role = Role.Button, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(size).themedSurface(theme.shape.face), Alignment.Center) {
            val shown = picture
            if (shown != null) {
                // The name below says who this is.
                Image(shown, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Text(
                    person.name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#",
                    style = when {
                        size >= 110.dp -> theme.type.title
                        size >= 90.dp -> theme.type.name
                        else -> theme.type.headline
                    },
                )
            }
        }
        Text(person.name.substringBefore(' '), maxLines = 1)
    }
}
