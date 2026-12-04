package dev.oneos.launcher.ui.people

import dev.oneos.launcher.ui.roomForIcons
import androidx.compose.ui.graphics.RectangleShape
import dev.oneos.launcher.ui.RowChevron
import dev.oneos.launcher.ui.raised
import dev.oneos.launcher.ui.holdable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.AttentionMark
import dev.oneos.launcher.ui.Perforation
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.theme.AttentionStyle
import dev.oneos.launcher.ui.theme.FavouritesLayout
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Slab
import dev.oneos.launcher.ui.theme.Text
import dev.oneos.launcher.ui.themedSurface
import java.util.Locale

/**
 * P-1: up to six favourite people, laid out as the active theme defines. A tap opens the person.
 *
 * Anyone in [waiting] has a missed call or an unread text nobody has answered, and is marked the
 * way the theme marks attention. The mark is never colour alone: TalkBack is told what is waiting,
 * and the layouts with room for words say it in words.
 */
@Composable
internal fun Favourites(
    people: List<Person>,
    waiting: Map<Person, Event>,
    photo: suspend (Person) -> ImageBitmap?,
    onOpen: (Person) -> Unit,
    onHold: (Person) -> Unit,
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
                        Face(person, size.dp * scale, waiting[person], photo, { onHold(person) }) { onOpen(person) }
                    }
                }
                Row(
                    Modifier.padding(start = 20.dp * scale),
                    horizontalArrangement = Arrangement.spacedBy(18.dp * scale),
                    verticalAlignment = Alignment.Top,
                ) {
                    people.drop(3).zip(listOf(80, 104, 72)).forEach { (person, size) ->
                        Face(person, size.dp * scale, waiting[person], photo, { onHold(person) }) { onOpen(person) }
                    }
                }
            }
        }

        // Six equal faces in three columns.
        FavouritesLayout.FaceGrid -> Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
            people.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { person -> Face(person, 88.dp, waiting[person], photo, { onHold(person) }) { onOpen(person) } }
                    repeat(3 - row.size) { Spacer(Modifier.width(88.dp)) }
                }
            }
        }

        // A numbered list, 01 to 06. What is waiting is named on the right, beside the mark.
        FavouritesLayout.NumberedList -> Column(modifier) {
            people.forEachIndexed { index, person ->
                val what = waiting[person]?.let { stringResource(waitingLabel(it)) }
                Rule()
                Row(
                    Modifier.fillMaxWidth().holdable({ onHold(person) }) { onOpen(person) }.heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(String.format(Locale.ROOT, "%02d", index + 1), style = theme.type.label, color = theme.colors.muted)
                    Column(Modifier.weight(1f)) {
                        Text(person.name, style = theme.type.item, maxLines = 1)
                        // Under the name in very large text, so the name is not cut to make room for it.
                        if (what != null && !roomForIcons()) Text(what, style = theme.type.label, color = theme.colors.attention)
                    }
                    if (what != null) {
                        if (roomForIcons()) Text(what, style = theme.type.label, color = theme.colors.attention)
                        AttentionMark(Modifier.size(8.dp))
                    }
                    RowChevron()
                }
            }
            Rule()
        }

        // Two columns of outlined tiles with the name at the bottom. Someone waiting is inverted,
        // with what is waiting written at the top.
        FavouritesLayout.Tiles -> TileGrid(people, modifier) { _, person, tile ->
            val what = waiting[person]?.let { stringResource(waitingLabel(it)) }
            val text = if (what != null) theme.colors.ground else theme.colors.ink
            Column(
                tile.heightIn(min = 128.dp)
                    .then(
                        if (what != null) Modifier.clip(theme.shape.container).background(theme.colors.ink)
                        else Modifier.themedSurface(theme.shape.container, raised = true),
                    )
                    .holdable({ onHold(person) }) { onOpen(person) },
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Empty when nothing waits, so the name keeps its place at the bottom.
                Text(what.orEmpty(), Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp), style = theme.type.label, color = text)
                Text(
                    person.name,
                    Modifier.padding(start = 14.dp, top = 4.dp, end = 14.dp, bottom = 14.dp),
                    style = theme.type.item,
                    color = text,
                    maxLines = 2,
                )
            }
        }

        // Two columns of ticket stubs: a perforation, the name, and in words what is waiting.
        FavouritesLayout.Stubs -> TileGrid(people, modifier) { _, person, tile ->
            val what = waiting[person]?.let { stringResource(waitingLabel(it)) }
            Row(
                tile.height(IntrinsicSize.Min).heightIn(min = 76.dp).raised(RectangleShape).background(theme.colors.surface).border(theme.shape.rule, theme.colors.line)
                    .holdable({ onHold(person) }) { onOpen(person) },
            ) {
                Spacer(Modifier.width(10.dp))
                Perforation(Modifier.fillMaxHeight())
                Column(
                    Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Text(person.name, style = theme.type.item, maxLines = 1)
                    if (what != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            AttentionMark(Modifier.size(8.dp))
                            Text(what, style = theme.type.label, color = theme.colors.attention)
                        }
                    }
                }
            }
        }

        // Round faces four to a row, as a phone's own share sheet shows people.
        FavouritesLayout.Avatars -> Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            people.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { person -> Face(person, 68.dp, waiting[person], photo, { onHold(person) }) { onOpen(person) } }
                    repeat(4 - row.size) { Spacer(Modifier.width(68.dp)) }
                }
            }
        }

        // Four circular docking ports with crosshair registration marks.
        FavouritesLayout.Ports -> Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            people.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { person -> PortFace(person, waiting[person], photo, { onHold(person) }) { onOpen(person) } }
                    repeat(4 - row.size) { Spacer(Modifier.width(68.dp)) }
                }
            }
        }

        // Two columns of slabs. Someone waiting takes one of the two loud colours, with what is
        // waiting written on it. Otherwise the first two take a quiet colour. No colour means anything
        // by itself: the words say it.
        FavouritesLayout.SlabTiles -> TileGrid(people, modifier) { index, person, tile ->
            val event = waiting[person]
            val plain = Slab(theme.colors.surface, theme.colors.ink)
            val slab = when {
                event is Event.Rang -> theme.colors.slabs.getOrNull(0)
                event is Event.Text -> theme.colors.slabs.getOrNull(3)
                else -> listOf(2, 1).getOrNull(index)?.let { theme.colors.slabs.getOrNull(it) }
            } ?: plain
            Column(
                tile.heightIn(min = 148.dp).raised(theme.shape.container).clip(theme.shape.container).background(slab.fill)
                    .holdable({ onHold(person) }) { onOpen(person) },
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    event?.let { stringResource(waitingLabel(it)) }.orEmpty(),
                    Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp),
                    style = theme.type.label,
                    color = slab.text,
                )
                Text(
                    person.name.substringBefore(' '),
                    Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 20.dp),
                    style = theme.type.headline,
                    color = slab.text,
                    maxLines = 1,
                )
            }
        }
    }
}

/** "Missed call" or "New text". */
private fun waitingLabel(event: Event): Int = when (event) {
    is Event.Rang -> R.string.call_missed
    is Event.Text -> R.string.favourite_new_text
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

/** Schematic's favourite face: a circular docking port with a crosshair registration mark. */
@Composable
private fun PortFace(
    person: Person,
    waiting: Event?,
    photo: suspend (Person) -> ImageBitmap?,
    onHold: () -> Unit,
    onClick: () -> Unit,
) {
    val theme = OneTheme.current
    val picture by produceState<ImageBitmap?>(null, person) { value = photo(person) }
    val what = waiting?.let { stringResource(waitingLabel(it)) }
    Column(
        Modifier.width(74.dp).holdable(onHold, onClick).semantics { if (what != null) stateDescription = what },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(74.dp), Alignment.Center) {
            val mark = if (waiting != null) theme.colors.accent else theme.colors.line
            Box(Modifier.fillMaxWidth().height(1.dp).background(mark))
            Box(Modifier.width(1.dp).fillMaxHeight().background(mark))
            Box(
                Modifier.size(62.dp)
                    .clip(theme.shape.face)
                    .then(
                        if (waiting != null) Modifier.themedSurface(theme.shape.face, raised = true).border(2.dp, theme.colors.attention, theme.shape.face)
                        else Modifier.themedSurface(theme.shape.face, raised = true),
                    ),
                Alignment.Center,
            ) {
                val shown = picture
                if (shown != null) {
                    Image(shown, contentDescription = null, Modifier.fillMaxSize().clip(theme.shape.face), contentScale = ContentScale.Crop)
                } else {
                    Text(
                        person.name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#",
                        style = theme.type.headline,
                        color = if (waiting != null) theme.colors.accent else theme.colors.ink,
                    )
                }
            }
        }
        Text(person.name.substringBefore(' '), maxLines = 1)
        if (what != null) Text(what, style = theme.type.label, color = theme.colors.attention, maxLines = 1)
    }
}

/**
 * P-10: the contact's photo when there is one, their initial otherwise, with their first name below.
 * Someone [waiting] carries the theme's attention mark, and TalkBack hears what is waiting.
 */
@Composable
private fun Face(
    person: Person,
    size: Dp,
    waiting: Event?,
    photo: suspend (Person) -> ImageBitmap?,
    onHold: () -> Unit,
    onClick: () -> Unit,
) {
    val theme = OneTheme.current
    val picture by produceState<ImageBitmap?>(null, person) { value = photo(person) }
    val what = waiting?.let { stringResource(waitingLabel(it)) }
    val style = theme.shape.attention.takeIf { waiting != null }
    Column(
        Modifier
            .width(size)
            .holdable(onHold, onClick)
            .semantics { if (what != null) stateDescription = what },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(size)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        when (style) {
                            AttentionStyle.Inverted -> Modifier.clip(theme.shape.face).background(theme.colors.ink)
                            AttentionStyle.Ring ->
                                Modifier.themedSurface(theme.shape.face, raised = true).border(3.dp, theme.colors.attention, theme.shape.face)
                            else -> Modifier.themedSurface(theme.shape.face, raised = true)
                        },
                    ),
                Alignment.Center,
            ) {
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
                        color = if (style == AttentionStyle.Inverted) theme.colors.ground else theme.colors.ink,
                    )
                }
            }
            if (style == AttentionStyle.Dot || style == AttentionStyle.Square) {
                // A small mark on the face's shoulder, ringed in the ground colour so it reads on a photo too.
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(size / 16)
                        .size(14.dp)
                        .clip(theme.shape.face)
                        .background(theme.colors.ground),
                    Alignment.Center,
                ) {
                    AttentionMark(Modifier.size(8.dp))
                }
            }
        }
        Text(person.name.substringBefore(' '), maxLines = 1)
    }
}
