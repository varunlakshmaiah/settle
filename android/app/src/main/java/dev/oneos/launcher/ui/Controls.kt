package dev.oneos.launcher.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import kotlin.math.abs
import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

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

/** A plain text action with no fill, such as "Not this". */
@Composable
fun TextAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = OneTheme.current
    Box(
        modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = theme.type.button, color = theme.colors.muted, maxLines = 1)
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

/** A section divider in the theme's rule thickness. */
@Composable
fun Rule(modifier: Modifier = Modifier) {
    val theme = OneTheme.current
    Spacer(modifier.fillMaxWidth().height(theme.shape.rule).background(theme.colors.line))
}

/** The one primary action on a screen. Its text names the action and what it acts on. */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val theme = OneTheme.current
    Box(
        modifier
            .clip(theme.shape.control)
            .background(if (enabled) theme.colors.accent else theme.colors.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = theme.type.button,
            color = if (enabled) theme.colors.onAccent else theme.colors.muted,
            maxLines = 1,
        )
    }
}

/** A secondary action, filled with `surface`. */
@Composable
fun QuietButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val theme = OneTheme.current
    Box(
        modifier
            .clip(theme.shape.control)
            .background(theme.colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = theme.type.button, maxLines = 1)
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
                    .clip(theme.shape.field)
                    .background(theme.colors.surface)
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
