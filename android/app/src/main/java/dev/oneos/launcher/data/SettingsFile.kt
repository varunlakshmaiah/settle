package dev.oneos.launcher.data

import dev.oneos.launcher.domain.ProfileName
import dev.oneos.launcher.domain.Profile
import dev.oneos.launcher.domain.Hours
import dev.oneos.launcher.domain.HoldMode
import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

/**
 * N-8: settings as a text file. Widgets and favourites are left out, since their ids mean nothing on another phone.
 * Pure Kotlin.
 */
object SettingsFile {

    private const val MARK = "settle"

    // The four swipes. A hand-edited file must not give rest itself an app to open (G-9).
    private val swipes = setOf("Type", "People", "Waiting", "Camera")

    fun write(settings: Settings): String {
        val p = Properties()
        p[MARK] = "1"
        p["theme"] = settings.theme.name
        p["darkTheme"] = settings.darkTheme?.name.orEmpty()
        p["tone"] = settings.toneLock.name
        p["hint"] = settings.gestureHint.toString()
        p["hold"] = settings.hold.name
        p["wallpaper"] = settings.wallpaper.toString()
        p["rotate"] = settings.rotate.toString()
        p["doubleTapLock"] = settings.doubleTapLock.toString()
        maps.forEach { (prefix, map) -> map(settings).forEach { (key, value) -> p[prefix + key] = value } }
        settings.hidden.forEach { p["hidden.$it"] = "" }
        p["quiet"] = settings.quiet?.toString().orEmpty()
        settings.profiles.forEach { (name, profile) -> p["profile." + name.name] = profile.encode() }
        settings.paused.forEach { p["paused.$it"] = "" }
        settings.letThrough.forEach { p["through.$it"] = "" }
        return StringWriter().also { p.store(it, "Settle settings") }.toString()
    }

    /** [onto] with what the file says added, or null when [text] is not such a file. */
    fun read(text: String, onto: Settings): Settings? {
        val p = Properties()
        try {
            p.load(StringReader(text))
        } catch (e: IllegalArgumentException) {
            return null
        }
        if (p.getProperty(MARK) == null) return null
        fun under(prefix: String) = p.stringPropertyNames().filter { it.startsWith(prefix) }
            .associate { it.removePrefix(prefix) to p.getProperty(it) }
        val dark = p.getProperty("darkTheme")
        return onto.copy(
            theme = named(p.getProperty("theme"), onto.theme),
            darkTheme = if (dark == null) onto.darkTheme else ThemeName.entries.firstOrNull { it.name == dark },
            toneLock = named(p.getProperty("tone"), onto.toneLock),
            gestureHint = p.getProperty("hint")?.toBooleanStrictOrNull() ?: onto.gestureHint,
            hold = named<HoldMode>(p.getProperty("hold"), onto.hold),
            wallpaper = p.getProperty("wallpaper")?.toBooleanStrictOrNull() ?: onto.wallpaper,
            rotate = p.getProperty("rotate")?.toBooleanStrictOrNull() ?: onto.rotate,
            doubleTapLock = p.getProperty("doubleTapLock")?.toBooleanStrictOrNull() ?: onto.doubleTapLock,
            swipeApps = onto.swipeApps + under("swipe.").filterKeys { it in swipes },
            // What is here wins, so reading a file never loses anything typed on this phone.
            aliases = under("alias.") + onto.aliases,
            links = under("link.") + onto.links,
            snippets = under("snippet.") + onto.snippets,
            hidden = onto.hidden + under("hidden.").keys,
            quiet = p.getProperty("quiet").let { if (it == null) onto.quiet else Hours.parse(it) },
            profiles = ProfileName.entries.mapNotNull { name -> Profile.decode(p.getProperty("profile." + name.name))?.let { name to it } }.toMap() + onto.profiles,
            paused = onto.paused + under("paused.").keys,
            letThrough = onto.letThrough + under("through.").keys,
        )
    }
}
