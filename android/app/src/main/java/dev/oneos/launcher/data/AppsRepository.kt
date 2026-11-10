package dev.oneos.launcher.data

import android.content.ComponentName
import android.content.Context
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

data class App(val name: String, val component: ComponentName, val user: UserHandle) {
    /** Names this app in the usage counts. Not shown to anyone. */
    val key: String get() = component.flattenToString() + "#" + user.hashCode()
}

interface AppsRepository {
    /** Every launchable app, kept current as apps are installed, removed or changed (T-4). */
    val apps: Flow<List<App>>

    suspend fun icon(app: App): ImageBitmap?

    fun launch(app: App)

    /** Android's own "App info" page for this app, where it can be stopped, cleared or removed (T-10). */
    fun showInfo(app: App)
}

class AndroidAppsRepository(private val context: Context) : AppsRepository {

    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val icons = ConcurrentHashMap<App, ImageBitmap>()

    override val apps: Flow<List<App>> = callbackFlow {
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
            launcherApps.getActivityList(null, user).map { App(it.label.toString(), it.componentName, user) }
        }.filter { it.component.packageName != context.packageName }
    }.flowOn(Dispatchers.IO)

    override suspend fun icon(app: App): ImageBitmap? = icons[app] ?: withContext(Dispatchers.IO) {
        val drawable = launcherApps.getActivityList(app.component.packageName, app.user)
            .firstOrNull { it.componentName == app.component }
            ?.getIcon(0) ?: return@withContext null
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

    override fun showInfo(app: App) {
        runCatching { launcherApps.startAppDetailsActivity(app.component, app.user, null, null) }
    }

    private companion object {
        const val ICON_DP = 48
    }
}
