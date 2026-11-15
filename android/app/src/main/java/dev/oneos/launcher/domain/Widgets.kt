package dev.oneos.launcher.domain

/** One widget on the Widgets screen (WG-1): Android's id for it and how tall the user made it. Nothing it shows. */
data class PlacedWidget(val id: Int, val heightDp: Int)

/** The Widgets column, top to bottom, and how it is kept in settings (WG-5). */
object WidgetColumn {

    /** What a swipe is given in `Settings.swipeApps` to open the Widgets screen instead of an app (G-9). */
    const val SWIPE_VALUE = "@widgets"

    fun encode(column: List<PlacedWidget>): String = column.joinToString(",") { "${it.id}:${it.heightDp}" }

    /** Anything that is not "id:height" is left out, so an old or damaged value never breaks the screen. */
    fun decode(stored: String?): List<PlacedWidget> = stored.orEmpty().split(',').mapNotNull { entry ->
        val (id, height) = entry.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
        PlacedWidget(id.toIntOrNull() ?: return@mapNotNull null, height.toIntOrNull() ?: return@mapNotNull null)
    }

    /** Moves a widget [by] places, stopping at either end. */
    fun move(column: List<PlacedWidget>, id: Int, by: Int): List<PlacedWidget> {
        val from = column.indexOfFirst { it.id == id }
        if (from < 0) return column
        val to = (from + by).coerceIn(0, column.lastIndex)
        return column.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun resize(column: List<PlacedWidget>, id: Int, heightDp: Int): List<PlacedWidget> =
        column.map { if (it.id == id) it.copy(heightDp = heightDp) else it }

    fun remove(column: List<PlacedWidget>, id: Int): List<PlacedWidget> = column.filterNot { it.id == id }
}
