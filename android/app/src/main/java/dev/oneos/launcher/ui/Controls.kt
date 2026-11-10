package dev.oneos.launcher.ui

import androidx.compose.foundation.background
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
