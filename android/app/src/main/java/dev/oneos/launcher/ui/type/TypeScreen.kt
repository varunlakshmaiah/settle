package dev.oneos.launcher.ui.type

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.R
import dev.oneos.launcher.data.App
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/** [active] is true once the swipe up has committed. Only then does the keyboard come up (T-1). */
@Composable
fun TypeScreen(
    viewModel: TypeViewModel,
    active: Boolean,
    onOpenPerson: (Person) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
) {
    val theme = OneTheme.current
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val list = rememberLazyListState()

    fun open(result: TypeResult) = when (result) {
        is TypeResult.Contact -> onOpenPerson(result.person) // T-8
        is TypeResult.Installed -> viewModel.open(result.app)
    }

    LaunchedEffect(active) {
        if (active) {
            focus.requestFocus()
            keyboard?.show()
        } else {
            focusManager.clearFocus()
        }
    }
    // A new query puts the best match back in view.
    LaunchedEffect(query) { list.scrollToItem(0) }

    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .imePadding()
            .padding(horizontal = theme.shape.screenPadding),
    ) {
        // L-5: the escape route, in sight whenever Type is open.
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            EscapeLink(stringResource(R.string.open_home_app_settings), onOpenHomeSettings)
            EscapeLink(stringResource(R.string.open_system_settings), onOpenSystemSettings)
        }

        // Results sit directly above the input, best match first.
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.Bottom) {
            if (results.isEmpty() && query.isNotBlank()) {
                item {
                    Text(
                        stringResource(R.string.type_no_match, query.trim()),
                        Modifier.padding(vertical = 16.dp),
                        color = theme.colors.muted,
                    )
                }
            }
            itemsIndexed(results, key = { _, result -> result.key() }) { index, result ->
                if (index == 0 && query.isNotBlank()) {
                    TopResult(result, viewModel) { open(result) }
                    if (results.size > 1) Rule()
                } else {
                    ResultRow(result, viewModel) { open(result) }
                }
            }
        }

        Rule()
        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = query,
                onValueChange = { viewModel.query.value = it },
                modifier = Modifier.weight(1f).focusRequester(focus),
                textStyle = theme.type.headline.copy(color = theme.colors.ink),
                singleLine = true,
                cursorBrush = SolidColor(theme.colors.accent),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Go,
                ),
                // T-5: Enter runs the top result. It does nothing until something is typed.
                keyboardActions = KeyboardActions(onGo = { if (query.isNotBlank()) results.firstOrNull()?.let(::open) }),
                decorationBox = { field ->
                    Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                stringResource(R.string.type_placeholder),
                                style = theme.type.headline,
                                color = theme.colors.muted,
                                maxLines = 1,
                            )
                        }
                        field()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clickable(
                            onClickLabel = stringResource(R.string.type_clear),
                            role = Role.Button,
                        ) { viewModel.query.value = "" },
                    contentAlignment = Alignment.Center,
                ) {
                    Glyph(Glyph.Cross, theme.colors.muted, size = 18.dp)
                }
            }
        }
    }
}

private fun TypeResult.key(): String = when (this) {
    is TypeResult.Contact -> "person:" + person.name + person.numbers.first()
    is TypeResult.Installed -> app.component.flattenToString() + app.user
}

private fun TypeResult.name(): String = when (this) {
    is TypeResult.Contact -> person.name
    is TypeResult.Installed -> app.name
}

@Composable
private fun TopResult(result: TypeResult, viewModel: TypeViewModel, onClick: () -> Unit) {
    val theme = OneTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(bottom = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.type_enter_opens), style = theme.type.label, color = theme.colors.accent)
            Text(result.name(), style = theme.type.name, maxLines = 2)
            if (result is TypeResult.Contact) {
                Text(stringResource(R.string.type_person_hint), style = theme.type.label, color = theme.colors.muted)
            }
        }
        if (result is TypeResult.Installed) AppIcon(result.app, viewModel, 52)
    }
}

@Composable
private fun ResultRow(result: TypeResult, viewModel: TypeViewModel, onClick: () -> Unit) {
    val theme = OneTheme.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (result is TypeResult.Installed) AppIcon(result.app, viewModel, 36)
        Text(result.name(), Modifier.weight(1f), style = theme.type.item, maxLines = 1)
        if (result is TypeResult.Contact) {
            Text(stringResource(R.string.type_person_hint), style = theme.type.label, color = theme.colors.muted)
        }
    }
}

/** The app's real icon inside the theme's icon tile shape. The row's text names the app. */
@Composable
private fun AppIcon(app: App, viewModel: TypeViewModel, sizeDp: Int) {
    val theme = OneTheme.current
    val icon by produceState(initialValue = null as androidx.compose.ui.graphics.ImageBitmap?, app) {
        value = viewModel.icon(app)
    }
    Box(Modifier.size(sizeDp.dp).clip(theme.shape.iconTile).background(theme.colors.surface)) {
        icon?.let { Image(it, contentDescription = null, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun EscapeLink(label: String, onClick: () -> Unit) {
    val theme = OneTheme.current
    Text(
        label,
        Modifier
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight(),
        style = theme.type.label,
        color = theme.colors.muted,
    )
}
