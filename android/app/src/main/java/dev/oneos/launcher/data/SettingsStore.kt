package dev.oneos.launcher.data

import android.content.Context
import dev.oneos.launcher.domain.HoldMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class ThemeName { Serif, Classic, Mono, Ink, Blocks, Ticket, Plain }

/** Whether the Serif theme follows the time of day or stays on one tone (TH-4). */
enum class ToneLock { FollowTime, Dawn, Day, Dusk, Night }

data class Settings(
    val theme: ThemeName = ThemeName.Serif,
    val toneLock: ToneLock = ToneLock.FollowTime,
    val gestureHint: Boolean = true,
    /** W-10. Off unless the user turns it on. */
    val hold: HoldMode = HoldMode.Off,
    /** TH-10: show the phone's own wallpaper behind the resting screen. Off unless the user turns it on. */
    val wallpaper: Boolean = false,
    /** G-9: a swipe given an app, by the name of the screen it otherwise leads to, to the app's key. */
    val swipeApps: Map<String, String> = emptyMap(),
)

interface SettingsStore {
    /** Null until the stored settings have been read, which takes a few milliseconds at start. */
    val settings: StateFlow<Settings?>

    fun set(settings: Settings)
}

/** The user's choices, in the app's private preferences. Nothing personal is kept here. */
class PreferencesSettingsStore(context: Context, scope: CoroutineScope) : SettingsStore {

    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    override val settings = MutableStateFlow<Settings?>(null)

    init {
        // Read off the main thread. The launcher draws nothing until it lands, so no wrong theme flashes.
        scope.launch(Dispatchers.IO) {
            val defaults = Settings()
            settings.value = Settings(
                theme = named(preferences.getString("theme", null), defaults.theme),
                toneLock = named(preferences.getString("tone", null), defaults.toneLock),
                gestureHint = preferences.getBoolean("hint", defaults.gestureHint),
                hold = named(preferences.getString("hold", null), defaults.hold),
                wallpaper = preferences.getBoolean("wallpaper", defaults.wallpaper),
                swipeApps = preferences.all.mapNotNull { (key, value) ->
                    if (key.startsWith("swipe.") && value is String) key.removePrefix("swipe.") to value else null
                }.toMap(),
            )
        }
    }

    override fun set(settings: Settings) {
        this.settings.value = settings
        preferences.edit().apply { preferences.all.keys.filter { it.startsWith("swipe.") }.forEach(::remove) }
            .putString("theme", settings.theme.name)
            .putString("tone", settings.toneLock.name)
            .putBoolean("hint", settings.gestureHint)
            .putString("hold", settings.hold.name)
            .putBoolean("wallpaper", settings.wallpaper)
            .apply { settings.swipeApps.forEach { (screen, app) -> putString("swipe.$screen", app) } }
            .apply()
    }

    // A name from an older build that no longer exists falls back to the default.
    private inline fun <reified T : Enum<T>> named(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
