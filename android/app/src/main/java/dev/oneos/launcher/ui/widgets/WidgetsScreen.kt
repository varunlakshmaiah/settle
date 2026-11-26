package dev.oneos.launcher.ui.widgets

import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.HoldAction
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import dev.oneos.launcher.R
import dev.oneos.launcher.data.WidgetOffer
import dev.oneos.launcher.data.WidgetsRepository
import dev.oneos.launcher.domain.PlacedWidget
import dev.oneos.launcher.domain.WidgetColumn
import dev.oneos.launcher.ui.HoldMenu
import dev.oneos.launcher.ui.LocalHoldMenu
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.RowChevron
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.holdable
import dev.oneos.launcher.ui.themedSurface
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

/**
 * WG-1: other apps' widgets, one under another at the full width of the screen. Settle draws the
 * frame in the theme; what is inside each frame is drawn by the widget's own app.
 */
@Composable
fun WidgetsScreen(
    widgets: WidgetsRepository,
    column: List<PlacedWidget>,
    onColumnChange: (List<PlacedWidget>) -> Unit,
    onAdd: (WidgetOffer) -> Unit,
) {
    val theme = OneTheme.current
    var picking by remember { mutableStateOf(false) }
    BackHandler(enabled = picking) { picking = false }
    if (picking) {
        WidgetPicker(widgets, onPick = { onAdd(it); picking = false }, onBack = { picking = false })
        return
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .imePadding()
            // WG-6: the side gutters stay empty, so the swipe back to rest can start there.
            .padding(horizontal = theme.shape.screenPadding)
            .padding(top = 24.dp, bottom = 16.dp),
    ) {
        Text(stringResource(R.string.widgets_title), Modifier.asHeading(), style = theme.type.title, maxLines = 1)
        LazyColumn(Modifier.weight(1f).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            itemsIndexed(column, key = { _, widget -> widget.id }) { index, widget ->
                PlacedWidgetView(widgets, widget, index, column, onColumnChange)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // WG-4: an empty screen says what it is for.
                    if (column.isEmpty()) Text(stringResource(R.string.widgets_empty), color = theme.colors.muted)
                    PrimaryButton(stringResource(R.string.widgets_add), glyph = Glyph.Plus) { picking = true }
                }
            }
        }
    }
}

@Composable
private fun PlacedWidgetView(
    widgets: WidgetsRepository,
    widget: PlacedWidget,
    index: Int,
    column: List<PlacedWidget>,
    onColumnChange: (List<PlacedWidget>) -> Unit,
) {
    val theme = OneTheme.current
    val context = LocalContext.current
    val info = remember(widget.id) { widgets.info(widget.id) }
    val remove = {
        widgets.discard(widget.id)
        onColumnChange(WidgetColumn.remove(column, widget.id))
    }
    // WG-5: the widget's app has been uninstalled.
    if (info == null) {
        Row(
            Modifier.fillMaxWidth().themedSurface(theme.shape.container).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.widgets_removed_app), Modifier.weight(1f), color = theme.colors.muted)
            QuietButton(stringResource(R.string.widget_remove), glyph = Glyph.Bin, onClick = remove)
        }
        return
    }
    val name = remember(widget.id) { info.loadLabel(context.packageManager) }
    val range = remember(widget.id) { widgets.resizeRange(widget.id) }
    val show = LocalHoldMenu.current
    val sure = stringResource(R.string.widget_remove_sure, name)
    // WG-3: what a hold offers. Only the moves and sizes that would change something are listed.
    val menu = HoldMenu(
        name,
        listOfNotNull(
            HoldAction(stringResource(R.string.widget_move_up), Glyph.ArrowUp) { onColumnChange(WidgetColumn.move(column, widget.id, -1)) }.takeIf { index > 0 },
            HoldAction(stringResource(R.string.widget_move_down), Glyph.ArrowDown) { onColumnChange(WidgetColumn.move(column, widget.id, +1)) }.takeIf { index < column.lastIndex },
            HoldAction(stringResource(R.string.widget_taller), Glyph.Taller) {
                onColumnChange(WidgetColumn.resize(column, widget.id, (widget.heightDp + STEP_DP).coerceAtMost(range.last)))
            }.takeIf { widget.heightDp < range.last },
            HoldAction(stringResource(R.string.widget_shorter), Glyph.Shorter) {
                onColumnChange(WidgetColumn.resize(column, widget.id, (widget.heightDp - STEP_DP).coerceAtLeast(range.first)))
            }.takeIf { widget.heightDp > range.first },
            // Its settings go with it, so a second tap that says so.
            HoldAction(stringResource(R.string.widget_remove), Glyph.Bin) { show(HoldMenu(name, listOf(HoldAction(sure, Glyph.Bin, remove)))) },
        ),
    )
    var widthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current.density
    LaunchedEffect(widthPx, widget.heightDp) {
        if (widthPx > 0) widgets.tellSize(widget.id, (widthPx / density).toInt(), widget.heightDp)
    }
    Column(Modifier.fillMaxWidth().themedSurface(theme.shape.container, raised = true).clip(theme.shape.container)) {
        AndroidView(
            factory = { widgets.createView(it, widget.id) },
            modifier = Modifier.fillMaxWidth().height(widget.heightDp.dp).onSizeChanged { widthPx = it.width }.holdFirst { show(menu) },
        )
        // The same menu from a tap, for anyone who does not hold, and by name for a screen reader.
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).holdable(onHold = { show(menu) }) { show(menu) }.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, Modifier.weight(1f), style = theme.type.label, color = theme.colors.muted, maxLines = 1)
            RowChevron()
        }
    }
}

private const val STEP_DP = 40

/**
 * WG-3: a hold anywhere on a widget opens Settle's menu, as on any home screen. It looks at the touch
 * before the widget does: a tap or a scroll goes on to the widget untouched, and only a finger held
 * still for the long-press time is taken, after which the widget is told the touch was cancelled.
 */
@Composable
private fun Modifier.holdFirst(onHold: () -> Unit): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(onHold)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val letGo = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed || (change.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                }
            }
            if (letGo != null) return@awaitEachGesture
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            current()
            // The rest of this touch is Settle's, so the widget does not also act on it.
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}
