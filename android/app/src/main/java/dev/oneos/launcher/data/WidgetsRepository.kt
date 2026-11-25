package dev.oneos.launcher.data

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle

/** A widget an installed app offers, as listed in Settle's picker (WG-2). */
data class WidgetOffer(val provider: ComponentName, val label: String, val appName: String, val minHeightDp: Int)

/** Other apps' widgets, hosted on the Widgets screen. The only code that touches Android's widget service. */
interface WidgetsRepository {
    /** Grouped by app name, then by label, A to Z. */
    fun offers(): List<WidgetOffer>
    /** Android's preview picture of the widget, or the app's icon when it has none. */
    fun preview(offer: WidgetOffer): Drawable?
    fun allocate(): Int
    fun bindIfAllowed(id: Int, provider: ComponentName): Boolean
    /** Android's own dialog asking the user to let Settle show this widget. */
    fun bindIntent(id: Int, provider: ComponentName): Intent
    fun needsSetup(id: Int): Boolean
    fun startSetup(activity: Activity, id: Int, requestCode: Int)
    fun discard(id: Int)
    /** Null when the widget's app has been removed (WG-5). */
    fun info(id: Int): AppWidgetProviderInfo?
    fun createView(context: Context, id: Int): AppWidgetHostView
    /** The heights the widget allows, in dp. */
    fun resizeRange(id: Int): IntRange
    fun tellSize(id: Int, widthDp: Int, heightDp: Int)
    fun startListening()
    fun stopListening()
}

class AndroidWidgetsRepository(private val context: Context) : WidgetsRepository {

    private val manager = AppWidgetManager.getInstance(context)
    private val host = AppWidgetHost(context, HOST_ID)
    private val density get() = context.resources.displayMetrics.density

    private fun dp(px: Int) = (px / density).toInt()

    override fun offers(): List<WidgetOffer> {
        val packages = context.packageManager
        return manager.installedProviders.map { info ->
            val appName = runCatching {
                packages.getApplicationLabel(packages.getApplicationInfo(info.provider.packageName, 0)).toString()
            }.getOrDefault(info.provider.packageName)
            WidgetOffer(info.provider, info.loadLabel(packages), appName, startHeight(info))
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, WidgetOffer::appName).thenBy(String.CASE_INSENSITIVE_ORDER, WidgetOffer::label))
    }

    // The height a widget asks for on a home screen grid when it says (Android 12 on), else its minimum.
    // Its minimum alone cuts many widgets short, the Clock app's included.
    private fun startHeight(info: AppWidgetProviderInfo): Int {
        val target = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) info.targetCellHeight * CELL_DP else 0
        return maxOf(dp(info.minHeight), target, MIN_HEIGHT_DP)
    }

    override fun preview(offer: WidgetOffer): Drawable? {
        val info = manager.installedProviders.firstOrNull { it.provider == offer.provider } ?: return null
        val dpi = context.resources.displayMetrics.densityDpi
        return info.loadPreviewImage(context, dpi) ?: info.loadIcon(context, dpi)
    }

    override fun allocate() = host.allocateAppWidgetId()

    override fun bindIfAllowed(id: Int, provider: ComponentName) = manager.bindAppWidgetIdIfAllowed(id, provider)

    override fun bindIntent(id: Int, provider: ComponentName): Intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)

    override fun needsSetup(id: Int): Boolean {
        val info = info(id) ?: return false
        if (info.configure == null) return false
        // A widget may say its setup screen is optional; then it is skipped, as stock launchers do.
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL == 0
    }

    override fun startSetup(activity: Activity, id: Int, requestCode: Int) =
        host.startAppWidgetConfigureActivityForResult(activity, id, 0, requestCode, null)

    override fun discard(id: Int) = host.deleteAppWidgetId(id)

    override fun info(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)

    override fun createView(context: Context, id: Int): AppWidgetHostView = host.createView(context, id, info(id))

    override fun resizeRange(id: Int): IntRange {
        val info = info(id) ?: return MIN_HEIGHT_DP..MIN_HEIGHT_DP
        val least = dp(if (info.minResizeHeight > 0) info.minResizeHeight else info.minHeight).coerceAtLeast(MIN_HEIGHT_DP)
        val most = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.maxResizeHeight > 0) dp(info.maxResizeHeight) else dp(info.minHeight) * 3
        return least..maxOf(least, most, startHeight(info))
    }

    override fun tellSize(id: Int, widthDp: Int, heightDp: Int) {
        manager.updateAppWidgetOptions(id, Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, heightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, heightDp)
        })
    }

    // Android hands over every widget's state at once, and a large one can be too large to hand over.
    override fun startListening() { runCatching { host.startListening() } }

    override fun stopListening() = host.stopListening()

    private companion object {
        const val HOST_ID = 1
        const val MIN_HEIGHT_DP = 40
        // shortcut: one home screen cell taken as 100 dp tall, about what stock launchers use on a phone.
        // Measure it per device if widgets start too short or too tall.
        const val CELL_DP = 100
    }
}
