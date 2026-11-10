package dev.oneos.launcher.ui.rest

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.ui.AttentionMark
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.TextAction
import dev.oneos.launcher.ui.theme.ContainerStyle
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import dev.oneos.launcher.ui.themedSurface
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

// One layout per theme (TH-2). Every one shows the same things: the date, the clock, at most one
// item, and the hint. None shows an icon, a badge or a count (R-5).

@Composable
private fun RestFrame(
    horizontal: Int,
    top: Int,
    bottom: Int = 12,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(OneTheme.current.colors.ground)
            .safeDrawingPadding()
            .padding(start = horizontal.dp, top = top.dp, end = horizontal.dp, bottom = bottom.dp),
        content = content,
    )
}

/** The clock on one line. TalkBack reads it as a time. */
@Composable
private fun ClockLine(clock: ClockText, modifier: Modifier = Modifier, color: Color = OneTheme.current.colors.ink) {
    Text(clock.time, modifier.semantics { contentDescription = clock.time }, style = OneTheme.current.type.clock, color = color, maxLines = 1)
}

/**
 * The item's label, words and two actions, stacked. [onAccent] is for a card drawn on the accent
 * fill, where every colour swaps. "Not this" is outlined where the theme outlines, plain elsewhere.
 */
@Composable
private fun CardBody(card: CardText, singleSentence: Boolean = false, onAccent: Boolean = false) {
    val theme = OneTheme.current
    val text = if (onAccent) theme.colors.onAccent else theme.colors.ink
    val quiet = if (onAccent) theme.colors.onAccent else theme.colors.muted
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            // Only a person waiting on an answer gets the attention mark. An event or alarm is just next.
            if (card.waiting && !onAccent) AttentionMark()
            Text(
                card.label,
                style = theme.type.label,
                color = if (onAccent) text else if (card.waiting) theme.colors.attention else theme.colors.muted,
            )
        }
        Text(if (singleSentence) card.sentence else card.headline, style = theme.type.headline, color = text, maxLines = 3)
        if (!singleSentence && card.quote != null) Text(card.quote, color = quiet, maxLines = 2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(card.primary, onAccent = onAccent, onClick = card.onPrimary)
            if (theme.shape.containerStyle == ContainerStyle.Bordered && !onAccent) {
                QuietButton(stringResource(R.string.rest_not_this), onClick = card.onNotThis)
            } else {
                TextAction(stringResource(R.string.rest_not_this), color = quiet, onClick = card.onNotThis)
            }
        }
    }
}

/** Serif: the date, then hours over minutes, then the one item as a sentence, then the hint. */
@Composable
internal fun StackedRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 32, top = 36) {
        Text(clock.date, color = theme.colors.muted)
        Text(
            "${clock.hours}\n${clock.minutes}",
            Modifier.padding(top = 8.dp).clearAndSetSemantics { contentDescription = clock.time },
            style = theme.type.clock,
        )
        Box(Modifier.weight(1f).padding(top = 40.dp)) { card?.let { CardBody(it, singleSentence = true) } }
        hint()
    }
}

/** Classic: clock and date centred, then one bordered card, then the compass. */
@Composable
internal fun CentredCardRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 24, top = 56, bottom = 16) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ClockLine(clock)
            Text(clock.date, Modifier.padding(top = 6.dp), color = theme.colors.muted)
        }
        Box(Modifier.weight(1f).padding(top = 56.dp)) {
            card?.let {
                Box(Modifier.fillMaxWidth().themedSurface(theme.shape.container).padding(20.dp)) { CardBody(it) }
            }
        }
        hint()
    }
}

/** Mono: date and week, the clock, how much of the day has gone, a ruled panel, then the grid. */
@Composable
internal fun PanelRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    val dayGone = (clock.now.hour * 60 + clock.now.minute) / (24f * 60f)
    RestFrame(horizontal = 28, top = 32, bottom = 16) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(clock.now.format(DateTimeFormatter.ofPattern("EEE d MMM")), style = theme.type.label, color = theme.colors.muted)
            Text(
                stringResource(R.string.rest_week, clock.now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)),
                style = theme.type.label,
                color = theme.colors.muted,
            )
        }
        ClockLine(clock, Modifier.padding(vertical = 20.dp))
        // The part of the day that has passed. Decorative: the clock already says the time.
        Box(Modifier.fillMaxWidth().height(2.dp).background(theme.colors.line).clearAndSetSemantics {}) {
            Box(Modifier.fillMaxWidth(dayGone).height(2.dp).background(theme.colors.ink))
        }
        Box(Modifier.weight(1f).padding(top = 48.dp)) {
            card?.let { card ->
                Column(Modifier.fillMaxWidth().border(theme.shape.rule, theme.colors.line)) {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (card.waiting) AttentionMark()
                        Text(
                            card.label,
                            style = theme.type.label,
                            color = if (card.waiting) theme.colors.attention else theme.colors.muted,
                        )
                    }
                    Rule()
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 18.dp), Arrangement.spacedBy(8.dp)) {
                        Text(card.headline, style = theme.type.headline, maxLines = 3)
                        card.quote?.let { Text(it, color = theme.colors.muted, maxLines = 2) }
                    }
                    Rule()
                    // Two full-width buttons side by side.
                    Row(Modifier.fillMaxWidth()) {
                        PrimaryButton(card.primary, Modifier.weight(1f), onClick = card.onPrimary)
                        TextAction(stringResource(R.string.rest_not_this), Modifier.weight(1f), theme.colors.ink, card.onNotThis)
                    }
                }
            }
        }
        hint()
    }
}

/** Ink: a date line between rules, the clock, a rule, the item as a headline, then the ruled hint. */
@Composable
internal fun PageRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 28, top = 32, bottom = 16) {
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(clock.now.format(DateTimeFormatter.ofPattern("EEEE")), style = theme.type.button)
            Text(clock.now.format(DateTimeFormatter.ofPattern("d MMMM")), style = theme.type.button)
        }
        Rule()
        ClockLine(clock, Modifier.padding(top = 20.dp, bottom = 16.dp))
        Rule()
        Box(Modifier.weight(1f).padding(top = 20.dp)) { card?.let { CardBody(it) } }
        hint()
    }
}

/** Blocks: a slab with the date and clock, a slab of accent with the item, then the hint tiles. */
@Composable
internal fun SlabsRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 16, top = 12, bottom = 12) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(theme.shape.container)
                .background(theme.colors.surface)
                .padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Bottom,
        ) {
            Text(clock.date, color = theme.colors.muted)
            ClockLine(clock)
        }
        card?.let {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().clip(theme.shape.container).background(theme.colors.accent).padding(28.dp)) {
                CardBody(it, onAccent = true)
            }
        }
        Spacer(Modifier.height(12.dp))
        hint()
    }
}
