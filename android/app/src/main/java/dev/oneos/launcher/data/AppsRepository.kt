package dev.oneos.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** [installed] is when it was first put on the phone, or 0 if that is not known (T-42). */
data class App(val name: String, val component: ComponentName, val user: UserHandle, val installed: Long = 0) {
    /** Names this app in the usage counts. Not shown to anyone. */
    val key: String = component.flattenToString() + "#" + user.hashCode()
}

/** T-19: one of the shortcuts an app offers to the home screen, such as a pinned chat. */
data class AppShortcut(val app: App, val id: String, val label: String)

interface AppsRepository {
    /** Every launchable app, kept current as apps are installed, removed or changed (T-4). */
    val apps: Flow<List<App>>

    suspend fun icon(app: App): ImageBitmap?

    fun launch(app: App)

    /** Android's own "App info" page for this app, where it can be stopped, cleared or removed (T-10). */
    fun showInfo(app: App)

    /** T-18: the packages that have a search screen another app may open with words. */
    suspend fun searchable(): Set<String>

    /** T-19: what [app] offers as shortcuts. Empty unless Settle is the home app. */
    suspend fun shortcuts(app: App): List<AppShortcut>

    fun launch(shortcut: AppShortcut)
}

class AndroidAppsRepository(private val context: Context, front: Front) : AppsRepository {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val icons = ConcurrentHashMap<App, ImageBitmap>()

    override val apps: Flow<List<App>> = front.share(callbackFlow {
        val callback = object : LauncherApps.Callback() {
            override fun onPackageAdded(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackageRemoved(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackageChanged(packageName: String, user: UserHandle) { trySend(Unit) }
            override fun onPackagesAvailable(names: Array<String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }
            override fun onPackagesUnavailable(names: Array<String>, user: UserHandle, replacing: Boolean) {
                trySend(Unit)
            }
        }
        launcherApps.registerCallback(callback, Handler(Looper.getMainLooper()))
        send(Unit)
        awaitClose { launcherApps.unregisterCallback(callback) }
    }.conflate().map {
        icons.clear()
        launcherApps.profiles.flatMap { user ->
            // A profile that is locked or going away can refuse. The other profiles still show (N-6).
            try {
                launcherApps.getActivityList(null, user).map { App(it.label.toString(), it.componentName, user, it.firstInstallTime) }
            } catch (e: RuntimeException) {
                emptyList()
            }
        }.filter { it.component.packageName != context.packageName }
    }.flowOn(Dispatchers.IO))

    override suspend fun icon(app: App): ImageBitmap? = icons[app] ?: withContext(Dispatchers.IO) {
        val drawable = launcherApps.getActivityList(app.component.packageName, app.user)
            .firstOrNull { it.componentName == app.component }
            ?.getBadgedIcon(0) ?: return@withContext null
        val size = (ICON_DP * context.resources.displayMetrics.density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(Canvas(bitmap))
        bitmap.asImageBitmap().also { icons[app] = it }
    }

    override fun launch(app: App) {
        // The app may have been removed since the list was read.
        runCatching { launcherApps.startMainActivity(app.component, app.user, null, null) }
    }

    override suspend fun searchable(): Set<String> = withContext(Dispatchers.IO) {
        context.packageManager.queryIntentActivities(Intent(Intent.ACTION_SEARCH), 0)
            .filter { it.activityInfo.exported }
            .mapTo(mutableSetOf()) { it.activityInfo.packageName }
    }

    override suspend fun shortcuts(app: App): List<AppShortcut> = withContext(Dispatchers.IO) {
        val query = LauncherApps.ShortcutQuery()
            .setPackage(app.component.packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
            )
        // Only the home app may read shortcuts. Anything else is refused, and then there are none.
        runCatching { launcherApps.getShortcuts(query, app.user).orEmpty() }.getOrDefault(emptyList())
            .filter { it.isEnabled }
            .sortedBy { it.rank }
            .map { AppShortcut(app, it.id, (it.shortLabel ?: it.longLabel ?: "").toString()) }
            .filter { it.label.isNotBlank() }
            .distinctBy { it.label }
    }

    override fun launch(shortcut: AppShortcut) {
        runCatching { launcherApps.startShortcut(shortcut.app.component.packageName, shortcut.id, null, null, shortcut.app.user) }
    }

    override fun showInfo(app: App) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
    }

    private companion object {
        const val ICON_DP = 48
    }
}
