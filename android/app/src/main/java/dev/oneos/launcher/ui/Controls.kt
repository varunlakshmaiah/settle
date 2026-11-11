package dev.oneos.launcher.ui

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
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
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
    onClick: () -> Unit,
) {
    val theme = OneTheme.current
    Box(
        modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = sidePadding),
        contentAlignment = Alignment.Center,
    ) {
        // Underlined, so an action with no box around it still reads as something to tap.
        Text(text, style = theme.type.button.copy(textDecoration = TextDecoration.Underline), color = color, maxLines = 2)
    }
}

/**
 * Lets [content] be swiped away sideways (W-4). Past a third of its width, or flicked, it goes.
 * TalkBack offers the same thing as an action named [label] (N-5).
 */
@Composable
fun SwipeToDismiss(label: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    var offset by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    val flick = with(LocalDensity.current) { 125.dp.toPx() }
    Box(
        Modifier
            .onSizeChanged { width = it.width }
            .semantics {
                customActions = listOf(CustomAccessibilityAction(label) { onDismiss(); true })
            }
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta -> offset += delta },
                onDragStopped = { velocity ->
                    val away = abs(offset) > width / 3f || abs(velocity) > flick && velocity * offset > 0
                    val end = if (!away) 0f else if (offset > 0) width.toFloat() else -width.toFloat()
                    animate(offset, end, animationSpec = tween(150)) { value, _ -> offset = value }
                    if (away) onDismiss()
                },
            )
            .offset { IntOffset(offset.roundToInt(), 0) },
    ) {
        content()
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
    onClick: () -> Unit,
) {
    val theme = OneTheme.current
    val fill = if (onAccent) theme.colors.onAccent else theme.colors.accent
    val label = if (onAccent) theme.colors.accent else theme.colors.onAccent
    Box(
        modifier
            // A disabled button is faded as well as unfilled. In the outlined themes it would
            // otherwise look like a working secondary button.
            .then(
                if (enabled) Modifier.raised(theme.shape.control).clip(theme.shape.control).background(fill)
                else Modifier.alpha(0.5f).themedSurface(theme.shape.control),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = theme.type.button,
            color = if (enabled) label else theme.colors.muted,
            // Two lines before anything is cut: the label names who a call or a text goes to (rule 2).
            maxLines = 2,
        )
    }
}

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
fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = OneTheme.current
    Box(
        modifier
            .themedSurface(theme.shape.control, raised = true)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = theme.type.button, maxLines = 2)
    }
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
        PrimaryButton(send, Modifier.align(Alignment.End).padding(vertical = 8.dp), enabled = value.isNotBlank(), onClick = onSend)
    }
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
            Box(
                Modifier
                    .themedSurface(theme.shape.field)
                    .heightIn(min = 52.dp)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(hint, color = theme.colors.muted, maxLines = 1)
                field()
            }
        },
    )
}
