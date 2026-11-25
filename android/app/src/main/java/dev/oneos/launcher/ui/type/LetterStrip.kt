package dev.oneos.launcher.ui.type

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/**
 * T-36: the letters down the edge of the A to Z list. A tap on one, or a drag along them, jumps to
 * the first app under that letter. While dragging, the letter shows large beside the strip.
 */
@Composable
fun LetterStrip(letters: List<Pair<Char, Int>>, onJump: (Int) -> Unit, modifier: Modifier = Modifier) {
    val theme = OneTheme.current
    var dragging by remember { mutableStateOf<Char?>(null) }
    var height by remember { mutableIntStateOf(1) }
    fun pick(y: Float) {
        val at = letters[(y / height * letters.size).toInt().coerceIn(0, letters.lastIndex)]
        if (at.first != dragging) onJump(at.second)
        dragging = at.first
    }
    Box(modifier.fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
        Column(
            Modifier
                .fillMaxHeight()
                // As wide as the widest letter at the current font size, so none is ever cut.
                .widthIn(min = 32.dp)
                .onSizeChanged { height = maxOf(it.height, 1) }
                // The drag is used up here, so it never moves the screen underneath.
                .pointerInput(letters) {
                    detectVerticalDragGestures(
                        onDragStart = { pick(it.y) },
                        onDragEnd = { dragging = null },
                        onDragCancel = { dragging = null },
                    ) { change, _ ->
                        change.consume()
                        pick(change.position.y)
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { (letter, position) ->
                val label = stringResource(R.string.type_jump_to, letter.toString())
                // An equal share each, so a tap and a drag at one height mean one letter, and none falls off the end.
                Box(
                    Modifier
                        .weight(1f)
                        .clickable(role = Role.Button) { onJump(position) }
                        .semantics { contentDescription = label }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val style = theme.type.label
                    BasicText(
                        letter.toString(),
                        style = style.copy(textAlign = TextAlign.Center, color = theme.colors.action),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.3f, maxFontSize = style.fontSize),
                    )
                }
            }
        }
        // The large letter sits to the left of the strip without taking any width, so the list never shifts.
        dragging?.let {
            Box(
                Modifier
                    .layout { measurable, _ ->
                        val bubble = measurable.measure(Constraints())
                        layout(0, 0) { bubble.place(-bubble.width - 8.dp.roundToPx(), -bubble.height / 2) }
                    }
                    .sizeIn(minWidth = 72.dp, minHeight = 72.dp)
                    .clip(theme.shape.container)
                    .background(theme.colors.surface)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(it.toString(), style = theme.type.title)
            }
        }
    }
}
