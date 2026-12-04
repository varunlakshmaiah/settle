package dev.oneos.launcher.ui

import androidx.compose.ui.res.stringResource
import dev.oneos.launcher.R
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.theme.AttentionStyle
import dev.oneos.launcher.ui.theme.ContainerStyle
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.text.input.KeyboardCapitalization
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/**
 * The fill behind a control or container: the theme's `surface`, with an outline in the themes
 * whose containers are bordered (in Mono and Ink the surface is the ground, so the outline is all there is).
 */
@Composable
fun Modifier.themedSurface(shape: Shape, raised: Boolean = false): Modifier {
    val theme = OneTheme.current
    val filled = (if (raised) raised(shape) else this).clip(shape).background(theme.colors.surface)
    val bordered = theme.shape.containerStyle == ContainerStyle.Bordered
    val dark = theme.colors.ground.luminance() < 0.5f
    return when {
        // No shadows in this theme: what can be pressed is outlined more heavily, in ink.
        raised && bordered && theme.shape.lift == 0.dp -> filled.border(theme.shape.rule * 1.5f, theme.colors.ink, shape)
        // A shadow does not show on a dark ground, so the edge is lit instead.
        raised && bordered && dark -> filled.border(theme.shape.rule, theme.colors.muted, shape)
        bordered -> filled.border(theme.shape.rule, theme.colors.line, shape)
        raised && dark -> filled.border(1.dp, theme.colors.ink.copy(alpha = 0.16f), shape)
        else -> filled
    }
}

/**
 * TH-9: lifts something that has its own fill off the ground, by the theme's `lift`. Does nothing
 * in a theme without shadows. Buttons and cards are raised; fields and plain rows are not.
 */
@Composable
fun Modifier.raised(shape: Shape): Modifier {
    val lift = OneTheme.current.shape.lift
    return if (lift > 0.dp) shadow(lift, shape) else this
}

/** Marks a row that opens something when tapped. Decorative: the row itself is the button. */
@Composable
fun RowChevron() = Glyph(Glyph.Right, OneTheme.current.colors.muted, size = 16.dp)

/** "Priya" for a contact, the whole number for someone who is not one. Used in button labels. */
fun Person.shortName(): String = if (name.any(Char::isLetter)) name.substringBefore(' ') else name

/** Marks something unanswered, in the way the theme marks it. */
@Composable
fun AttentionMark(modifier: Modifier = Modifier) {
    val theme = OneTheme.current
    Canvas(modifier.size(6.dp)) {
        when (theme.shape.attention) {
            AttentionStyle.Dot -> drawCircle(theme.colors.attention)
            AttentionStyle.Ring -> drawCircle(theme.colors.attention, style = Stroke(size.minDimension / 4))
            AttentionStyle.Square -> drawRect(theme.colors.attention)
            AttentionStyle.Inverted -> drawRect(theme.colors.ink) // Ink has no colour. A solid block stands in.
        }
    }
}

/** Marks a section title, so a screen reader can jump between sections (N-5). */
fun Modifier.asHeading(): Modifier = semantics { heading() }

/** A plain text action with no fill, such as "Not this". */
@Composable
fun TextAction(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = OneTheme.current.colors.action,
    // Zero where the action lines up with text above it at a screen's edge.
    sidePadding: Dp = 18.dp,
    glyph: Glyph? = null,
    onClick: () -> Unit,
) {
    val theme = OneTheme.current
    Row(
        modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = sidePadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        glyph?.let { Glyph(it, color, size = iconSize(theme.type.button)) }
        // Underlined, so an action with no box around it still reads as something to tap.
        Text(text, style = theme.type.button.copy(textDecoration = TextDecoration.Underline), color = color, maxLines = 2)
    }
}

/**
 * A row that a sideways swipe slides aside to show buttons (G-10): [swipeRight] behind a swipe to the
 * right, drawn as icons beside the row that says who they act on, and [swipeLeft], in words, behind a
 * swipe to the left. The swipe only shows them. Anything happens only from a tap on a button (rule 2). Where [dismiss] is given, a swipe to
 * the left takes the row away instead, past a third of its width or flicked (W-4). A direction with
 * nothing behind it is left to the screen, so the swipe back out of People still works. TalkBack offers
 * every button and the dismissal as actions on the row (N-5).
 */
@Composable
fun SwipeRow(
    swipeRight: List<HoldAction> = emptyList(),
    swipeLeft: List<HoldAction> = emptyList(),
    dismiss: HoldAction? = null,
    /** What is in the row. Something newer in the same row starts where a row starts. */
    item: Any? = null,
    content: @Composable () -> Unit,
) {
    var offset by remember { mutableFloatStateOf(0f) }
    val shown by rememberUpdatedState(item)
    LaunchedEffect(item) { if (offset < 0f) offset = 0f }
    var width by remember { mutableIntStateOf(1) }
    var rightSide by remember { mutableIntStateOf(0) }
    var leftSide by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val flick = with(density) { 125.dp.toPx() }
    val scope = rememberCoroutineScope()
    val right by rememberUpdatedState(swipeRight)
    val left by rememberUpdatedState(swipeLeft)
    val away by rememberUpdatedState(dismiss)

    fun slide(to: Float, then: () -> Unit = {}) = scope.launch {
        animate(offset, to, animationSpec = tween(150)) { value, _ -> offset = value }
        then()
    }
    fun moveBy(delta: Float) {
        val most = if (right.isEmpty()) 0f else rightSide.toFloat()
        val least = if (away != null) -width.toFloat() else if (left.isEmpty()) 0f else -leftSide.toFloat()
        offset = (offset + delta).coerceIn(least, most)
    }
    fun settle(velocity: Float) {
        val gone = away
        if (gone != null && offset < 0) {
            val sliding = shown
            val out = -offset > width / 3f || velocity < -flick
            slide(if (out) -width.toFloat() else 0f) { if (out) {
                gone.run()
                // Something newer came into the row while it slid.
                if (shown != sliding) offset = 0f
            } }
            return
        }
        val open = if (offset > 0) rightSide.toFloat() else -leftSide.toFloat()
        val stay = if (abs(velocity) > flick) velocity * offset > 0 else abs(offset) > abs(open) / 2
        slide(if (stay) open else 0f)
    }
    val tap: (() -> Unit) -> Unit = { action -> slide(0f); action() }

    Box(
        Modifier
            .onSizeChanged { width = it.width }
            .pointerInput(Unit) {
                val tracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    tracker.resetTracking()
                    tracker.addPointerInputChange(down)
                    val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        val before = offset
                        moveBy(over)
                        // Unconsumed, the swipe goes on to the screen: nothing is behind this side.
                        if (offset != before) change.consume()
                    } ?: return@awaitEachGesture
                    horizontalDrag(drag.id) { change ->
                        tracker.addPointerInputChange(change)
                        moveBy(change.positionChange().x)
                        change.consume()
                    }
                    settle(tracker.calculateVelocity().x)
                }
            },
    ) {
        val side = with(density) { (width * 0.8f).toDp() }
        Box(
            Modifier
                .matchParentSize()
                // Only the strip the row has moved off is drawn, so the buttons never show through the row.
                .drawWithContent {
                    if (offset > 0) clipRect(right = offset) { this@drawWithContent.drawContent() }
                    if (offset < 0) clipRect(left = size.width + offset) { this@drawWithContent.drawContent() }
                }
                .clearAndSetSemantics {},
        ) {
            // Only the side being opened is there, so the other side's buttons can neither show nor be pressed.
            // Both are there at rest, hidden under the row, to be measured.
            if (offset >= 0) SwipeIcons(swipeRight, Modifier.align(Alignment.CenterStart).widthIn(max = side).onSizeChanged { rightSide = it.width }, tap)
            if (offset <= 0) SwipeButtons(swipeLeft, Modifier.align(Alignment.CenterEnd).widthIn(max = side).onSizeChanged { leftSide = it.width }, tap)
        }
        Box(
            Modifier
                .offset { IntOffset(offset.roundToInt(), 0) }
                // Takes the touches the row itself leaves, so a hidden button is never pressed through it.
                .pointerInput(Unit) {},
        ) {
            CompositionLocalProvider(LocalRowActions provides swipeRight + swipeLeft + listOfNotNull(dismiss), content = content)
            // An open row closes on a tap, instead of doing what a tap on it would.
            if (offset != 0f) {
                Box(Modifier.matchParentSize().clearAndSetSemantics {}.pointerInput(Unit) { detectTapGestures { slide(0f) } })
            }
        }
    }
}

/** The icon buttons a swipe right shows. The first is filled, as the likeliest one. */
@Composable
private fun SwipeIcons(actions: List<HoldAction>, modifier: Modifier, onTap: (() -> Unit) -> Unit) {
    val theme = OneTheme.current
    Row(modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        actions.forEachIndexed { index, action ->
            val first = index == 0
            Box(
                Modifier
                    .size(56.dp)
                    .then(
                        if (first) Modifier.raised(theme.shape.control).clip(theme.shape.control).background(theme.colors.accent)
                        else Modifier.themedSurface(theme.shape.control, raised = true),
                    )
                    .clickable(role = Role.Button, onClickLabel = action.label) { onTap(action.run) }
                    .semantics { contentDescription = action.label },
                contentAlignment = Alignment.Center,
            ) {
                Glyph(action.glyph, if (first) theme.colors.onAccent else theme.colors.ink, size = 24.dp)
            }
        }
    }
}

/** The buttons a swipe left shows, in words. The first is filled, as the likeliest one. */
@Composable
private fun SwipeButtons(actions: List<HoldAction>, modifier: Modifier, onTap: (() -> Unit) -> Unit) {
    Row(modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        actions.forEachIndexed { index, action ->
            if (index == 0) PrimaryButton(action.label, Modifier.weight(1f, fill = false)) { onTap(action.run) }
            else QuietButton(action.label, Modifier.weight(1f, fill = false)) { onTap(action.run) }
        }
    }
}

/** A level from 0 to 100, set by a tap or a drag along it. For TalkBack it is an adjustable value named [label]. */
@Composable
fun Slider(percent: Int, label: String, glyph: Glyph, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val theme = OneTheme.current
    val change by rememberUpdatedState(onChange)
    var width by remember { mutableIntStateOf(1) }
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Glyph(glyph, theme.colors.ink, size = iconSize(theme.type.body))
        Canvas(
            Modifier
                .weight(1f)
                .height(48.dp)
                .onSizeChanged { width = it.width }
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(percent.toFloat(), 0f..100f)
                    setProgress { change(it.roundToInt().coerceIn(0, 100)); true }
                }
                .pointerInput(Unit) {
                    var last = -1
                    fun at(x: Float) {
                        val now = (x / width * 100).roundToInt().coerceIn(0, 100)
                        if (now != last) change(now)
                        last = now
                    }
                    awaitEachGesture {
                        // A tap, or a drag along it. A swipe across it belongs to the screen, and sets nothing (G-5).
                        val down = awaitFirstDown()
                        var along = false
                        while (true) {
                            val touch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (touch.isConsumed) break
                            val moved = touch.position - down.position
                            // Sooner than the screen would take it, so dragging along it never turns into leaving.
                            if (!along) along = abs(moved.x) > viewConfiguration.touchSlop / 2 && abs(moved.x) > abs(moved.y)
                            val up = touch.changedToUp()
                            if (along || up && moved.getDistance() < viewConfiguration.touchSlop) {
                                at(touch.position.x)
                                touch.consume()
                            }
                            if (up) break
                        }
                    }
                },
        ) {
            val y = size.height / 2
            val x = size.width * percent / 100f
            val cap = if (theme.shape.icon.round) StrokeCap.Round else StrokeCap.Butt
            drawLine(theme.colors.muted, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), cap)
            drawLine(theme.colors.accent, Offset(0f, y), Offset(x, y), 6.dp.toPx(), cap)
            val r = 10.dp.toPx()
            val thumb = x.coerceIn(r, (size.width - r).coerceAtLeast(r))
            if (theme.shape.icon.round) drawCircle(theme.colors.accent, r, Offset(thumb, y))
            else drawRect(theme.colors.accent, Offset(thumb - r, y - r), Size(2 * r, 2 * r))
        }
    }
}

/** A perforation: a dashed line in the theme's rule colour and thickness, down or across whatever it is given. */
@Composable
fun Perforation(modifier: Modifier = Modifier, vertical: Boolean = true) {
    val theme = OneTheme.current
    Canvas(if (vertical) modifier.width(theme.shape.rule) else modifier.height(theme.shape.rule)) {
        val end = if (vertical) Offset(size.width / 2, size.height) else Offset(size.width, size.height / 2)
        val start = if (vertical) Offset(size.width / 2, 0f) else Offset(0f, size.height / 2)
        drawLine(
            theme.colors.line, start, end,
            strokeWidth = theme.shape.rule.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
        )
    }
}

/** A state stamped on at a slight tilt: an outlined label, in the attention colour when someone is waiting. */
@Composable
fun Stamp(text: String, waiting: Boolean, modifier: Modifier = Modifier) {
    val theme = OneTheme.current
    val color = if (waiting) theme.colors.attention else theme.colors.muted
    Text(
        text,
        modifier.rotate(-5f).border(2.dp, color).padding(horizontal = 9.dp, vertical = 3.dp),
        style = theme.type.button,
        color = color,
        maxLines = 1,
    )
}

/** A section divider in the theme's rule thickness. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    val theme = OneTheme.current
    Spacer(modifier.fillMaxWidth().height(theme.shape.rule).background(theme.colors.line))
}

/** The one primary action on a screen. Its text names the action and what it acts on. */
@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    // For a button that itself sits on an accent fill: the two colours swap.
    onAccent: Boolean = false,
    glyph: Glyph? = null,
    onClick: () -> Unit,
) {
    val theme = OneTheme.current
    val fill = if (onAccent) theme.colors.onAccent else theme.colors.accent
    val label = if (onAccent) theme.colors.accent else theme.colors.onAccent
    ButtonFrame(
        modifier
            // A disabled button is faded as well as unfilled. In the outlined themes it would
            // otherwise look like a working secondary button.
            .then(
                if (enabled) Modifier.raised(theme.shape.control).clip(theme.shape.control).background(fill)
                else Modifier.alpha(0.5f).themedSurface(theme.shape.control),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        text,
        if (enabled) label else theme.colors.muted,
        glyph,
    )
}

/** What the two buttons share: a label in the middle, with its icon before it if it has one (TH-13). */
@Composable
private fun ButtonFrame(modifier: Modifier, text: String, color: Color, glyph: Glyph?) {
    val style = OneTheme.current.type.button
    Row(
        modifier.heightIn(min = 48.dp).padding(horizontal = if (glyph == null) 22.dp else 18.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        glyph?.let { Glyph(it, color, size = iconSize(style)) }
        // Two lines before anything is cut: the label names who a call or a text goes to (rule 2).
        Text(text, Modifier.weight(1f, fill = false), style = style, color = color, maxLines = 2)
    }
}

/**
 * A small tile in the theme's icon shape, for an app's own icon or one of Settle's. Both take the same
 * place at the start of a row, so a list of mixed rows keeps one left edge.
 */
@Composable
fun IconTile(size: Dp, inset: Dp = 0.dp, content: @Composable BoxScope.() -> Unit) = Box(
    Modifier.size(size).themedSurface(OneTheme.current.shape.iconTile).padding(inset),
    contentAlignment = Alignment.Center,
    content = content,
)

/** Buttons side by side, moving to a new line when they do not fit: long names, large text. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ButtonRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** A secondary action, filled with `surface`. */
@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, glyph: Glyph? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val theme = OneTheme.current
    ButtonFrame(
        modifier
            .themedSurface(theme.shape.control, raised = true)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        text,
        if (enabled) theme.colors.ink else theme.colors.muted,
        glyph,
    )
}

/**
 * A reply field with its Send button, for use inside a scrolling list. When the field takes focus
 * and the keyboard comes up, the list scrolls so the field and the button are both in view.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReplyBox(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    send: String,
    modifier: Modifier = Modifier,
    onSend: () -> Unit,
) {
    val intoView = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    Column(modifier.fillMaxWidth().bringIntoViewRequester(intoView)) {
        Field(
            value,
            onValueChange,
            hint,
            Modifier.fillMaxWidth().onFocusEvent { focus ->
                // After the keyboard has had time to take its space.
                if (focus.isFocused) scope.launch { delay(350); intoView.bringIntoView() }
            },
            singleLine = false,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        PrimaryButton(send, Modifier.align(Alignment.End).padding(vertical = 8.dp), enabled = value.isNotBlank(), glyph = Glyph.Send, onClick = onSend)
    }
}

/**
 * What is typed into a field that [source] also holds. The field itself says what is typed, and takes
 * from [source] only what was put there from elsewhere. Redrawing it from a collected [source] instead
 * runs a frame late, and letters typed quickly are lost or change places.
 */
@Composable
fun rememberTyped(source: StateFlow<String>): MutableState<TextFieldValue> {
    val typed = remember(source) { mutableStateOf(source.value.let { TextFieldValue(it, TextRange(it.length)) }) }
    LaunchedEffect(source) {
        // Text put in from outside (a help row, a key typed on rest) leaves the cursor at its end.
        source.collect { if (it != typed.value.text) typed.value = TextFieldValue(it, TextRange(it.length)) }
    }
    return typed
}

/** A text input in the theme's control shape, with a hint shown while it is empty. */
@Composable
fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    glyph: Glyph? = null,
    onClear: (() -> Unit)? = null,
) {
    val theme = OneTheme.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = theme.type.body.copy(color = theme.colors.ink),
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4,
        cursorBrush = SolidColor(theme.colors.accent),
        keyboardOptions = keyboardOptions,
        decorationBox = { field ->
            Row(
                Modifier
                    .themedSurface(theme.shape.field)
                    .heightIn(min = 52.dp)
                    .padding(
                        start = if (glyph == null) 22.dp else 18.dp,
                        end = if (onClear != null && value.isNotEmpty()) 6.dp else if (glyph == null) 22.dp else 18.dp,
                        top = 12.dp,
                        bottom = 12.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                glyph?.let { Glyph(it, theme.colors.muted, size = iconSize(theme.type.body)) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(hint, color = theme.colors.muted, maxLines = 1)
                    field()
                }
                if (onClear != null && value.isNotEmpty()) {
                    val clearLabel = stringResource(R.string.type_clear)
                    Box(
                        Modifier
                            .size(48.dp)
                            .clickable(role = Role.Button, onClick = onClear)
                            .semantics { contentDescription = clearLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Glyph(Glyph.Cross, theme.colors.muted, size = iconSize(theme.type.body))
                    }
                }
            }
        },
    )
}
