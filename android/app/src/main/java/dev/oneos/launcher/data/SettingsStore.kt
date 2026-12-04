package dev.oneos.launcher.data

import java.time.LocalDateTime
import dev.oneos.launcher.domain.ProfileName
import dev.oneos.launcher.domain.Profile
import dev.oneos.launcher.domain.Hours
import android.content.Context
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.PlacedWidget
import dev.oneos.launcher.domain.WidgetColumn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class ThemeName { Serif, Classic, Mono, Ink, Blocks, Ticket, Plain, Garden, Clear, Bloom, Colours, Schematic, Slate, Signal }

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
    /** T-29: a word typed in Type, to the key of the app it always opens first. */
    val aliases: Map<String, String> = emptyMap(),
    /** T-28: a first word, to the link it opens. "{query}" in the link is replaced by the words after it. */
    val links: Map<String, String> = emptyMap(),
    /** T-30: a name, to the text Type copies for it. Written by the user, kept only on the phone. */
    val snippets: Map<String, String> = emptyMap(),
    /** WG-1, WG-5: the Widgets screen, top to bottom. Only ids and heights, never what a widget shows. */
    val widgets: List<PlacedWidget> = emptyList(),
    /** T-43: the keys of apps left out of the lists shown with nothing typed. */
    val hidden: Set<String> = emptySet(),
    /** W-15: packages whose notifications are never held. */
    val letThrough: Set<String> = emptySet(),
    /** T-45: the keys of apps that wait before they open. */
    val paused: Set<String> = emptySet(),
    /** P-21: the ids of contacts chosen as favourites, in their order. */
    val favourites: List<Long> = emptyList(),
    /** W-16: null for none. */
    val quiet: Hours? = null,
    /** W-17: the ids of contacts whose notifications are never held. */
    val peopleThrough: Set<Long> = emptySet(),
    /** R-11: the ids of contacts whose chat messages may take the resting card. */
    val chatsOnRest: Set<Long> = emptySet(),
    /** R-13: contact id to when the user chose to reply to them later. Only the id and the time. */
    val replyLater: Map<Long, Long> = emptyMap(),
    /** P-24: contact id to the SIM for their calls and texts. */
    val simFor: Map<Long, Int> = emptyMap(),
    /** N-11: turn with the phone. */
    val rotate: Boolean = false,
    /** R-10 */
    val doubleTapLock: Boolean = false,
    /** N-9 */
    val profiles: Map<ProfileName, Profile> = emptyMap(),
    /** TH-12: the theme while Android's dark theme is on, or null for the same one. */
    val darkTheme: ThemeName? = null,
)

// Maps are kept one entry to a key, under a prefix, so no separator can clash with what was typed.
internal val maps = listOf<Pair<String, (Settings) -> Map<String, String>>>(
    "swipe." to Settings::swipeApps, "alias." to Settings::aliases, "link." to Settings::links, "snippet." to Settings::snippets,
)

/** N-9: the profile whose hours these are, if any. */
fun Settings.profileAt(now: LocalDateTime): ProfileName? = ProfileName.entries.firstOrNull { profiles[it]?.active(now) == true }

/** The theme that is showing is the one that changes: the profile's, the one for Android's dark theme, or the main one (TH-12, N-9). */
fun Settings.withTheme(chosen: ThemeName, now: LocalDateTime, dark: Boolean = false): Settings {
    val profile = profileAt(now)?.takeIf { profiles[it]?.theme != null }
    return when {
        profile != null -> copy(profiles = profiles + (profile to profiles.getValue(profile).copy(theme = chosen.name)))
        dark && darkTheme != null -> copy(darkTheme = chosen)
        else -> copy(theme = chosen)
    }
}

/** N-9: the settings as they are at [now], with the profile whose hours these are laid over them. */
fun Settings.at(now: LocalDateTime): Settings {
    val profile = profileAt(now)?.let { profiles[it] } ?: return this
    val theme = ThemeName.entries.firstOrNull { it.name == profile.theme }
    return copy(
        theme = theme ?: this.theme,
        darkTheme = if (theme != null) null else darkTheme,
        hold = profile.hold,
        hidden = hidden + profile.hidden,
    )
}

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
                swipeApps = stored("swipe."),
                aliases = stored("alias."),
                links = stored("link."),
                snippets = stored("snippet."),
                widgets = WidgetColumn.decode(preferences.getString("widgets", null)),
                hidden = preferences.getStringSet("hidden", null).orEmpty().toSet(),
                letThrough = preferences.getStringSet("letThrough", null).orEmpty().toSet(),
                paused = preferences.getStringSet("paused", null).orEmpty().toSet(),
                favourites = preferences.getString("favourites", null).orEmpty().split(',').mapNotNull(String::toLongOrNull),
                quiet = Hours.parse(preferences.getString("quiet", null)),
                peopleThrough = preferences.getStringSet("peopleThrough", null).orEmpty().mapNotNull(String::toLongOrNull).toSet(),
                chatsOnRest = preferences.getStringSet("chatsOnRest", null).orEmpty().mapNotNull(String::toLongOrNull).toSet(),
                simFor = stored("sim.").mapNotNull { (id, sim) -> (id.toLongOrNull() ?: return@mapNotNull null) to (sim.toIntOrNull() ?: return@mapNotNull null) }.toMap(),
                replyLater = stored("later.").mapNotNull { (id, at) -> (id.toLongOrNull() ?: return@mapNotNull null) to (at.toLongOrNull() ?: return@mapNotNull null) }.toMap(),
                rotate = preferences.getBoolean("rotate", false),
                doubleTapLock = preferences.getBoolean("doubleTapLock", false),
                profiles = ProfileName.entries.mapNotNull { name -> Profile.decode(preferences.getString("profile." + name.name, null))?.let { name to it } }.toMap(),
                darkTheme = ThemeName.entries.firstOrNull { it.name == preferences.getString("darkTheme", null) },
            )
        }
    }

    override fun set(settings: Settings) {
        this.settings.value = settings
        preferences.edit().apply { preferences.all.keys.filter { key -> maps.any { key.startsWith(it.first) } }.forEach(::remove) }
            .putString("theme", settings.theme.name)
            .putString("tone", settings.toneLock.name)
            .putBoolean("hint", settings.gestureHint)
            .putString("hold", settings.hold.name)
            .putBoolean("wallpaper", settings.wallpaper)
            .putString("widgets", WidgetColumn.encode(settings.widgets))
            .putStringSet("hidden", settings.hidden)
            .putStringSet("letThrough", settings.letThrough)
            .putString("darkTheme", settings.darkTheme?.name)
            .putStringSet("paused", settings.paused)
            .putString("quiet", settings.quiet?.toString())
            .apply { preferences.all.keys.filter { it.startsWith("sim.") }.forEach(::remove) }
            .apply { settings.simFor.forEach { (id, sim) -> putString("sim.$id", sim.toString()) } }
            .apply { preferences.all.keys.filter { it.startsWith("later.") }.forEach(::remove) }
            .apply { settings.replyLater.forEach { (id, at) -> putString("later.$id", at.toString()) } }
            .putBoolean("rotate", settings.rotate)
            .putBoolean("doubleTapLock", settings.doubleTapLock)
            .putStringSet("peopleThrough", settings.peopleThrough.map(Long::toString).toSet())
            .putStringSet("chatsOnRest", settings.chatsOnRest.map(Long::toString).toSet())
            .apply { settings.profiles.forEach { (name, profile) -> putString("profile." + name.name, profile.encode()) } }
            .putString("favourites", settings.favourites.joinToString(","))
            .apply { maps.forEach { (prefix, map) -> map(settings).forEach { (key, value) -> putString(prefix + key, value) } } }
            .apply()
    }

    private fun stored(prefix: String): Map<String, String> = preferences.all.mapNotNull { (key, value) ->
        if (key.startsWith(prefix) && value is String) key.removePrefix(prefix) to value else null
    }.toMap()
}

// A name from an older build that no longer exists falls back to the default.
internal inline fun <reified T : Enum<T>> named(name: String?, fallback: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: fallback
