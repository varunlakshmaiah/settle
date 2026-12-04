package dev.oneos.launcher.ui.rest

import androidx.compose.ui.semantics.customActions
import dev.oneos.launcher.ui.roomForIcons
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.WindowInsets
import dev.oneos.launcher.ui.LocalWallpaper
import androidx.compose.ui.graphics.RectangleShape
import dev.oneos.launcher.ui.raised
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.ui.AttentionMark
import dev.oneos.launcher.ui.Perforation
import dev.oneos.launcher.ui.Stamp
import dev.oneos.launcher.ui.ButtonRow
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
            // Over a wallpaper, a veil of the ground colour keeps the clock and the card readable (TH-10).
            .background(OneTheme.current.colors.ground.copy(alpha = if (LocalWallpaper.current) 0.6f else 1f))
            // Not the keyboard: rest has no field, and Type's keyboard would squeeze the clock and leave it small.
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(start = horizontal.dp, top = top.dp, end = horizontal.dp, bottom = bottom.dp),
        content = content,
    )
}

/** R-9: a tap, named for TalkBack, that leaves the hold to the resting screen. The touch target reaches 48 dp by itself. */
@Composable
private fun Modifier.tapped(label: Int, clock: ClockText, onTap: () -> Unit): Modifier =
    combinedClickable(onClickLabel = stringResource(label), onLongClick = clock.onHold, onClick = onTap).semantics { customActions = clock.actions }

/**
 * The clock on one line. It shrinks to fit the width it is given, so a wide time, a narrow phone
 * or a raised system font size never cuts a digit off. TalkBack reads it as a time.
 */
@Composable
private fun ClockLine(
    clock: ClockText,
    modifier: Modifier = Modifier,
    align: TextAlign = TextAlign.Start,
    lines: Int = 1,
) {
    val theme = OneTheme.current
    BasicText(
        if (lines == 1) clock.time else "${clock.hours}\n${clock.minutes}",
        modifier.fillMaxWidth().tapped(R.string.open_alarms, clock, clock.onClock).clearAndSetSemantics { contentDescription = clock.time },
        style = theme.type.clock.copy(color = theme.colors.figure, textAlign = align),
        maxLines = lines,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(minFontSize = theme.type.headline.fontSize, maxFontSize = theme.type.clock.fontSize),
    )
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
    val notThis = if (onAccent) theme.colors.onAccent else theme.colors.action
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
        ButtonRow {
            PrimaryButton(card.primary, onAccent = onAccent, onClick = card.onPrimary)
            if (theme.shape.containerStyle == ContainerStyle.Bordered && !onAccent) {
                QuietButton(stringResource(R.string.rest_not_this), onClick = card.onNotThis)
            } else {
                TextAction(stringResource(R.string.rest_not_this), color = notThis, onClick = card.onNotThis)
            }
        }
    }
}

/** Serif: the date, then hours over minutes, then the one item as a sentence, then the hint. */
@Composable
internal fun StackedRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 32, top = 36) {
        Column(Modifier.weight(1f)) {
            Text(clock.date, Modifier.tapped(R.string.open_today, clock, clock.onDate), color = theme.colors.muted)
            // The clock gives way: in the largest text the card's buttons must not run under the hint.
            ClockLine(clock, Modifier.weight(1f, fill = false).padding(top = 8.dp), lines = 2)
            Box(Modifier.padding(top = if (roomForIcons()) 40.dp else 20.dp)) { card?.let { CardBody(it, singleSentence = true) } }
        }
        hint()
    }
}

/** Classic: clock and date centred, then one bordered card, then the compass. */
@Composable
internal fun CentredCardRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 24, top = 56, bottom = 16) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            ClockLine(clock, align = TextAlign.Center)
            Text(clock.date, Modifier.padding(top = 6.dp).tapped(R.string.open_today, clock, clock.onDate), color = theme.colors.muted)
        }
        Box(Modifier.weight(1f).padding(top = 56.dp)) {
            card?.let {
                Box(Modifier.fillMaxWidth().themedSurface(theme.shape.container, raised = true).padding(20.dp)) { CardBody(it) }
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
            Text(clock.now.format(DateTimeFormatter.ofPattern("EEE d MMM")), Modifier.tapped(R.string.open_today, clock, clock.onDate), style = theme.type.label, color = theme.colors.muted)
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
                        TextAction(stringResource(R.string.rest_not_this), Modifier.weight(1f), theme.colors.ink, onClick = card.onNotThis)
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
            Text(clock.now.format(DateTimeFormatter.ofPattern("EEEE")), Modifier.tapped(R.string.open_today, clock, clock.onDate), style = theme.type.button)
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
            Text(clock.date, Modifier.tapped(R.string.open_today, clock, clock.onDate), color = theme.colors.muted)
            ClockLine(clock)
        }
        card?.let {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().raised(theme.shape.container).clip(theme.shape.container).background(theme.colors.accent).padding(28.dp)) {
                CardBody(it, onAccent = true)
            }
        }
        Spacer(Modifier.height(12.dp))
        hint()
    }
}

/**
 * Ticket: a tab head with the day and date, the clock in a ruled box, then the one item as a
 * coupon with a perforated edge and its state stamped on. "Not this" tears the coupon away.
 */
@Composable
internal fun CouponRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 22, top = 20, bottom = 16) {
        Row(
            Modifier.fillMaxWidth().background(theme.colors.ink).padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(clock.now.format(DateTimeFormatter.ofPattern("EEEE")), Modifier.tapped(R.string.open_today, clock, clock.onDate), style = theme.type.button, color = theme.colors.ground)
            Text(clock.now.format(DateTimeFormatter.ofPattern("d MMMM")), style = theme.type.button, color = theme.colors.ground)
        }
        // The struck face sits high in its line, so the box is padded at the top only.
        Box(Modifier.fillMaxWidth().border(theme.shape.rule, theme.colors.line).padding(start = 14.dp, top = 16.dp, end = 14.dp)) {
            ClockLine(clock)
        }
        Box(Modifier.weight(1f).padding(top = 28.dp)) { card?.let { Coupon(it) } }
        hint()
    }
}

/**
 * The stub and its perforation stay put. What is torn off is the part to the right of the dashes:
 * on "Not this" it slides away from the stub and the next one settles in. This is the one authored
 * motion in the theme, and it ends at once when the system has animations removed.
 */
@Composable
private fun Coupon(card: CardText) {
    val theme = OneTheme.current
    val tearOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    Box(Modifier.fillMaxWidth().raised(RectangleShape).background(theme.colors.surface).border(theme.shape.rule, theme.colors.line)) {
        // The perforation takes its height from the words beside it, however many lines their buttons need.
        Box(Modifier.matchParentSize()) { Perforation(Modifier.padding(start = 14.dp).fillMaxHeight()) }
        AnimatedContent(
            targetState = card,
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp + theme.shape.rule).clipToBounds(),
            contentKey = { it.sentence },
            transitionSpec = {
                fadeIn(tween(180, delayMillis = 160, easing = tearOut)) togetherWith
                    (slideOutHorizontally(tween(260, easing = tearOut)) { it } + fadeOut(tween(260, easing = tearOut)))
            },
            label = "coupon",
        ) { shown ->
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // The stamp says in words what the red means, so the state is never colour alone.
                Stamp(shown.label, shown.waiting, Modifier.align(Alignment.End))
                Text(shown.headline, style = theme.type.headline, maxLines = 3)
                shown.quote?.let { Text(it, color = theme.colors.muted, maxLines = 2) }
                ButtonRow(Modifier.padding(top = 4.dp)) {
                    PrimaryButton(shown.primary, onClick = shown.onPrimary)
                    QuietButton(stringResource(R.string.rest_not_this), onClick = shown.onNotThis)
                }
            }
        }
    }
}

/** Plain: the date, the clock on one line, the item, and the hint. Nothing else. */
@Composable
internal fun PlainRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 24, top = 40) {
        Text(clock.date, Modifier.tapped(R.string.open_today, clock, clock.onDate), color = theme.colors.muted)
        ClockLine(clock, Modifier.padding(top = 6.dp))
        Box(Modifier.weight(1f).padding(top = 44.dp)) { card?.let { CardBody(it) } }
        hint()
    }
}

/** Schematic: a coordinate rail, a split clock and one bracketed panel. */
@Composable
internal fun SchematicRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 24, top = 40) {
        Box(Modifier.fillMaxSize()) {
            // Decorative coordinate rail. The clock and card carry all of the meaning.
            Box(Modifier.fillMaxHeight().width(1.dp).background(theme.colors.line).clearAndSetSemantics {})
            repeat(7) { index ->
                Box(
                    Modifier.padding(top = (index * 120).dp).width(11.dp).height(1.dp).background(theme.colors.line),
                )
            }
            Column(Modifier.fillMaxSize().padding(start = 32.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(clock.date, Modifier.tapped(R.string.open_today, clock, clock.onDate), style = theme.type.label, color = theme.colors.muted)
                    if (roomForIcons()) Text(stringResource(R.string.theme_schematic), style = theme.type.label, color = theme.colors.muted)
                }
                SplitClock(clock, Modifier.padding(top = 48.dp))
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(8.dp).height(8.dp).border(1.dp, theme.colors.accent))
                    Text(stringResource(R.string.schematic_local_time), style = theme.type.label, color = theme.colors.muted)
                }
                Box(Modifier.weight(1f).padding(top = 48.dp).verticalScroll(rememberScrollState())) {
                    card?.let { SchematicPanel(it, clock) }
                }
                hint()
            }
        }
    }
}

@Composable
private fun SplitClock(clock: ClockText, modifier: Modifier = Modifier) {
    val theme = OneTheme.current
    Row(
        modifier.fillMaxWidth().tapped(R.string.open_alarms, clock, clock.onClock).clearAndSetSemantics { contentDescription = clock.time },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val size = TextAutoSize.StepBased(minFontSize = theme.type.headline.fontSize, maxFontSize = theme.type.clock.fontSize)
        BasicText(clock.hours, style = theme.type.clock.copy(color = theme.colors.figure), maxLines = 1, softWrap = false, autoSize = size)
        BasicText(" / ", style = theme.type.clock.copy(color = theme.colors.accent), maxLines = 1, softWrap = false, autoSize = size)
        BasicText(clock.minutes, style = theme.type.clock.copy(color = theme.colors.figure), maxLines = 1, softWrap = false, autoSize = size)
    }
}

@Composable
private fun SchematicPanel(card: CardText, clock: ClockText) {
    val theme = OneTheme.current
    Box(Modifier.fillMaxWidth().themedSurface(theme.shape.container, raised = true)) {
        // Registration corners: a visual bracket, not another icon or status mark.
        Box(Modifier.align(Alignment.TopStart).width(18.dp).height(3.dp).background(theme.colors.accent))
        Box(Modifier.align(Alignment.TopStart).width(3.dp).height(18.dp).background(theme.colors.accent))
        Box(Modifier.align(Alignment.BottomEnd).width(18.dp).height(3.dp).background(theme.colors.accent))
        Box(Modifier.align(Alignment.BottomEnd).width(3.dp).height(18.dp).background(theme.colors.accent))
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (card.waiting) AttentionMark()
                    Text(stringResource(R.string.schematic_incoming), style = theme.type.label, color = if (card.waiting) theme.colors.attention else theme.colors.muted)
                }
                Text(clock.now.format(DateTimeFormatter.ofPattern("HH:mm")), style = theme.type.label, color = theme.colors.muted)
            }
            Text(card.headline, style = theme.type.name, maxLines = 3)
            card.quote?.let { Text(it, color = theme.colors.muted, maxLines = 2) }
            ButtonRow {
                PrimaryButton(card.primary, onClick = card.onPrimary)
                TextAction(stringResource(R.string.rest_not_this), color = theme.colors.action, onClick = card.onNotThis)
            }
        }
    }
}

/**
 * N-11: wider than tall, in any theme. The date and the clock take one half, the item and the hint the
 * other. One layout for all ten, from each theme's own colours, type, shape and hint.
 */
@Composable
internal fun WideRest(clock: ClockText, card: CardText?, hint: @Composable () -> Unit) {
    val theme = OneTheme.current
    RestFrame(horizontal = 28, top = 20, bottom = 12) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                Text(clock.date, Modifier.tapped(R.string.open_today, clock, clock.onDate), color = theme.colors.muted)
                ClockLine(clock, Modifier.padding(top = 6.dp))
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    card?.let {
                        val bare = theme.shape.containerStyle == ContainerStyle.Bare
                        // It scrolls where the largest text leaves it no room.
                        Box(
                            (if (bare) Modifier else Modifier.fillMaxWidth().themedSurface(theme.shape.container).padding(20.dp))
                                .verticalScroll(rememberScrollState()),
                        ) { CardBody(it) }
                    }
                }
                hint()
            }
        }
    }
}
