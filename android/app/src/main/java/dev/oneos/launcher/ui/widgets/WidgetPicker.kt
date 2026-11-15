package dev.oneos.launcher.ui.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.oneos.launcher.R
import dev.oneos.launcher.data.WidgetOffer
import dev.oneos.launcher.data.WidgetsRepository
import dev.oneos.launcher.ui.RowChevron
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.holdable
import dev.oneos.launcher.ui.people.BackRow
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** WG-2: every widget the installed apps offer, under each app's name, with Android's preview of it. */
@Composable
internal fun WidgetPicker(widgets: WidgetsRepository, onPick: (WidgetOffer) -> Unit, onBack: () -> Unit) {
    val theme = OneTheme.current
    val previewPx = with(LocalDensity.current) { 88.dp.roundToPx() }
    // Reading every app's widgets and pictures is slow, so it happens off the main thread.
    val offers by produceState<List<Pair<WidgetOffer, ImageBitmap?>>?>(null) {
        value = withContext(Dispatchers.IO) {
            widgets.offers().map { offer ->
                offer to widgets.preview(offer)?.let { picture ->
                    val scale = previewPx.toFloat() / maxOf(picture.intrinsicWidth, picture.intrinsicHeight, 1)
                    picture.toBitmap(
                        (picture.intrinsicWidth * scale).toInt().coerceAtLeast(1),
                        (picture.intrinsicHeight * scale).toInt().coerceAtLeast(1),
                    ).asImageBitmap()
                }
            }
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .padding(horizontal = theme.shape.screenPadding)
            .padding(top = 16.dp, bottom = 16.dp),
    ) {
        // N-5: the title wraps rather than being cut at the largest font size.
        BackRow(stringResource(R.string.widgets_pick_title), stringResource(R.string.widgets_back), maxLines = 2, onBack = onBack)
        val shown = offers ?: return@Column
        LazyColumn(Modifier.weight(1f).padding(top = 8.dp)) {
            if (shown.isEmpty()) item { Text(stringResource(R.string.widgets_none_offered), color = theme.colors.muted) }
            shown.groupBy { it.first.appName }.forEach { (app, entries) ->
                item(key = "app:$app") {
                    Text(app, Modifier.padding(top = 18.dp, bottom = 6.dp).asHeading(), style = theme.type.label, color = theme.colors.muted)
                }
                items(entries, key = { it.first.provider.flattenToString() }) { (offer, picture) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).holdable(onHold = null) { onPick(offer) }.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        picture?.let { Image(it, contentDescription = null) }
                        Text(offer.label, Modifier.weight(1f), style = theme.type.item)
                        RowChevron()
                    }
                }
            }
        }
    }
}
