package dev.oneos.launcher.ui.settings

import androidx.compose.runtime.saveable.rememberSaveable
import dev.oneos.launcher.data.withTheme
import dev.oneos.launcher.data.profileAt
import androidx.compose.ui.platform.LocalConfiguration
import android.os.Build
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.oneos.launcher.service.LockService
import androidx.compose.ui.platform.LocalContext
import java.util.Date
import java.time.ZoneId
import java.time.LocalDate
import android.text.format.DateFormat
import dev.oneos.launcher.domain.ProfileName
import dev.oneos.launcher.domain.Profile
import dev.oneos.launcher.domain.Hours
import dev.oneos.launcher.ui.roomForIcons
import androidx.compose.ui.text.style.TextAlign
import dev.oneos.launcher.ui.iconSize
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.RowChevron
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import dev.oneos.launcher.CrashGuard
import dev.oneos.launcher.ui.copyText
import androidx.compose.runtime.setValue
import dev.oneos.launcher.data.App
import dev.oneos.launcher.ui.rest.HintEntry
import dev.oneos.launcher.ui.rest.hintEntries
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.domain.WidgetColumn
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.ToneLock
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.Field
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import dev.oneos.launcher.ui.Rule
import dev.oneos.launcher.ui.people.BackRow
import dev.oneos.launcher.ui.rememberPermission
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import dev.oneos.launcher.ui.theme.phoneColours
import dev.oneos.launcher.ui.theme.themeFor
import java.time.LocalDateTime

/** The one settings screen (5.10): theme, favourite people, gesture hint, home app, and permissions. */
@Composable
fun SettingsScreen(
    settings: Settings,
    now: LocalDateTime,
    notificationAccess: Boolean,
    systemApps: SystemApps,
    apps: List<App>,
    names: Map<Long, String>,
    onChange: (Settings) -> Unit,
    onSave: () -> Unit,
    onRead: () -> Unit,
    onClose: () -> Unit,
    onBecomeSmsApp: () -> Unit = {},
) {
    val theme = OneTheme.current
    BackHandler(onBack = onClose)
    // G-9: the swipe whose choices are open, one at a time.
    var choosing by remember { mutableStateOf<HintEntry?>(null) }
    var choosingDark by remember { mutableStateOf(false) }
    var choosingQuiet by remember { mutableStateOf(false) }
    var choosingProfile by remember { mutableStateOf<ProfileName?>(null) }
    Column(
        Modifier
            .fillMaxSize()
            .background(theme.colors.ground)
            .safeDrawingPadding()
            .padding(horizontal = theme.shape.screenPadding)
            .padding(top = 24.dp),
    ) {
        BackRow(stringResource(R.string.settings), stringResource(R.string.settings_back), onClose)
        LazyColumn(Modifier.weight(1f)) {
            // TH-1: the change applies at once and is remembered.
            item { Section(R.string.settings_theme, Glyph.Palette) }
            items(ThemeName.entries) { name ->
                Choice(
                    label = stringResource(themeLabel(name)),
                    // A profile that shows its own theme now is the one whose theme is chosen (TH-1, N-9).
                    chosen = (settings.profileAt(now)?.let { settings.profiles[it]?.theme } ?: settings.theme.name) == name.name,
                    preview = { ThemePreview(name, settings.toneLock, now) },
                ) { onChange(settings.withTheme(name, now)) }
            }

            // TH-4: only Serif has tones.
            if (settings.theme == ThemeName.Serif || settings.darkTheme == ThemeName.Serif) {
                item { Section(R.string.settings_tone, Glyph.Sun) }
                items(ToneLock.entries) { lock ->
                    Choice(stringResource(toneLabel(lock)), chosen = settings.toneLock == lock) {
                        onChange(settings.copy(toneLock = lock))
                    }
                }
            }

            // TH-12: one row until it is opened, so the list of themes is not there twice.
            item {
                val shown = settings.darkTheme?.let { stringResource(themeLabel(it)) } ?: stringResource(R.string.dark_theme_same)
                StateRow(stringResource(R.string.settings_dark_theme), shown, attention = false, glyph = Glyph.Moon) { choosingDark = !choosingDark }
            }
            if (choosingDark) {
                item {
                    Choice(stringResource(R.string.dark_theme_same), chosen = settings.darkTheme == null) {
                        onChange(settings.copy(darkTheme = null))
                        choosingDark = false
                    }
                }
                items(ThemeName.entries, key = { "dark:" + it.name }) { name ->
                    Choice(
                        label = stringResource(themeLabel(name)),
                        chosen = settings.darkTheme == name,
                        preview = { ThemePreview(name, settings.toneLock, now) },
                    ) {
                        onChange(settings.copy(darkTheme = name))
                        choosingDark = false
                    }
                }
            }

            // TH-10: the phone's own wallpaper, chosen in Android's own chooser.
            item { Section(R.string.settings_wallpaper, Glyph.Image) }
            item {
                Choice(stringResource(R.string.wallpaper_off), chosen = !settings.wallpaper) { onChange(settings.copy(wallpaper = false)) }
            }
            item {
                Choice(stringResource(R.string.wallpaper_on), chosen = settings.wallpaper) { onChange(settings.copy(wallpaper = true)) }
            }
            item {
                Explained(R.string.wallpaper_how) {
                    QuietButton(stringResource(R.string.choose_wallpaper), glyph = Glyph.Image) { systemApps.chooseWallpaper() }
                }
            }

            item { Section(R.string.settings_hint, Glyph.Show) }
            item {
                Choice(stringResource(R.string.settings_hint_on), chosen = settings.gestureHint) {
                    onChange(settings.copy(gestureHint = true))
                }
            }
            item {
                Choice(stringResource(R.string.settings_hint_off), chosen = !settings.gestureHint) {
                    onChange(settings.copy(gestureHint = false))
                }
            }

            // N-10
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) item {
                StateRow(stringResource(R.string.settings_language), LocalConfiguration.current.locales[0].let { it.getDisplayLanguage(it) }, attention = false, glyph = Glyph.Languages) { systemApps.openLanguage() }
            }

            // N-11
            item { Section(R.string.settings_rotate, Glyph.Rotate) }
            item { Choice(stringResource(R.string.setting_off), chosen = !settings.rotate) { onChange(settings.copy(rotate = false)) } }
            item { Choice(stringResource(R.string.setting_on), chosen = settings.rotate) { onChange(settings.copy(rotate = true)) } }

            // R-10
            item { Section(R.string.settings_lock, Glyph.Lock) }
            item { Choice(stringResource(R.string.setting_off), chosen = !settings.doubleTapLock) { onChange(settings.copy(doubleTapLock = false)) } }
            item { Choice(stringResource(R.string.setting_on), chosen = settings.doubleTapLock) { onChange(settings.copy(doubleTapLock = true)) } }
            if (settings.doubleTapLock) item {
                var allowed by remember { mutableStateOf(LockService.allowed) }
                LifecycleResumeEffect(Unit) {
                    allowed = LockService.allowed
                    onPauseOrDispose {}
                }
                Explained(R.string.lock_service_how) {
                    if (!allowed) QuietButton(stringResource(R.string.lock_allow), glyph = Glyph.Shield, onClick = systemApps::openAccessibility)
                }
            }

            // G-9: each swipe leads to its own screen unless given an app.
            item { Section(R.string.settings_swipes, Glyph.Swipe) }
            item { Text(stringResource(R.string.settings_swipes_how), Modifier.padding(bottom = 10.dp), color = theme.colors.muted) }
            hintEntries.forEach { entry ->
                val key = entry.destination.name
                val chosen = settings.swipeApps[key]?.let { app -> apps.firstOrNull { it.key == app } }
                val widgetsChosen = settings.swipeApps[key] == WidgetColumn.SWIPE_VALUE
                item(key = "swipe:$key") {
                    val shown = if (widgetsChosen) stringResource(R.string.widgets_title) else chosen?.name ?: stringResource(entry.label)
                    StateRow(stringResource(entry.swipe), shown, attention = false, glyph = entry.glyph) {
                        choosing = if (choosing == entry) null else entry
                    }
                }
                if (choosing == entry) {
                    item(key = "own:$key") {
                        Choice(stringResource(R.string.swipe_own_screen, stringResource(entry.label)), chosen = chosen == null && !widgetsChosen) {
                            onChange(settings.copy(swipeApps = settings.swipeApps - key))
                            choosing = null
                        }
                    }
                    // G-9, WG-1: the Widgets screen, built in like the swipe's own screen.
                    item(key = "widgets:$key") {
                        Choice(stringResource(R.string.swipe_own_screen, stringResource(R.string.widgets_title)), chosen = widgetsChosen) {
                            onChange(settings.copy(swipeApps = settings.swipeApps + (key to WidgetColumn.SWIPE_VALUE)))
                            choosing = null
                        }
                    }
                    items(apps, key = { "app:$key:" + it.key }) { app ->
                        Choice(app.name, chosen = chosen == app) {
                            onChange(settings.copy(swipeApps = settings.swipeApps + (key to app.key)))
                            choosing = null
                        }
                    }
                }
            }

            // T-29: short words, set from Type; here they can only be seen and removed.
            item { Section(R.string.settings_aliases, Glyph.Word) }
            item { Text(stringResource(R.string.settings_aliases_how), Modifier.padding(bottom = 10.dp), color = theme.colors.muted) }
            items(settings.aliases.entries.sortedBy { it.key }, key = { "alias:" + it.key }) { (word, key) ->
                val name = apps.firstOrNull { it.key == key }?.name ?: key.substringBefore('/')
                Entry(stringResource(R.string.alias_row, word, name), word) { onChange(settings.copy(aliases = settings.aliases - word)) }
            }

            // T-43: hidden from Type; here they are brought back.
            if (settings.hidden.isNotEmpty()) {
                item { Section(R.string.settings_hidden, Glyph.Hide) }
                item { Text(stringResource(R.string.settings_hidden_how), Modifier.padding(bottom = 10.dp), color = theme.colors.muted) }
                items(settings.hidden.sorted(), key = { "hidden:$it" }) { key ->
                    val name = apps.firstOrNull { it.key == key }?.name ?: key.substringBefore('/')
                    Entry(name, name) { onChange(settings.copy(hidden = settings.hidden - key)) }
                }
            }

            // T-45: set from Type; here they are seen and removed.
            if (settings.paused.isNotEmpty()) {
                item { Section(R.string.settings_paused, Glyph.Hourglass) }
                item { Text(stringResource(R.string.settings_paused_how), Modifier.padding(bottom = 10.dp), color = theme.colors.muted) }
                items(settings.paused.sorted(), key = { "paused:$it" }) { key ->
                    val name = apps.firstOrNull { it.key == key }?.name ?: key.substringBefore('/')
                    Entry(name, name) { onChange(settings.copy(paused = settings.paused - key)) }
                }
            }

            // T-28
            item { Section(R.string.settings_links, Glyph.Link) }
            item {
                PairEditor(R.string.settings_links_how, R.string.link_word, R.string.link_url, KeyboardType.Uri) { word, url ->
                    onChange(settings.copy(links = settings.links + (word.lowercase() to url)))
                }
            }
            items(settings.links.entries.sortedBy { it.key }, key = { "link:" + it.key }) { (word, url) ->
                Entry("$word  $url", word) { onChange(settings.copy(links = settings.links - word)) }
            }

            // T-30
            item { Section(R.string.settings_snippets, Glyph.Clipboard) }
            item {
                PairEditor(R.string.settings_snippets_how, R.string.snippet_name, R.string.snippet_text, KeyboardType.Text) { name, text ->
                    onChange(settings.copy(snippets = settings.snippets + (name to text)))
                }
            }
            items(settings.snippets.entries.sortedBy { it.key.lowercase() }, key = { "snippet:" + it.key }) { (name, _) ->
                Entry(name, name) { onChange(settings.copy(snippets = settings.snippets - name)) }
            }

            item { Section(R.string.settings_hold, Glyph.Hourglass) }
            items(HoldMode.entries) { mode ->
                Choice(stringResource(holdLabel(mode)), chosen = settings.hold == mode) { onChange(settings.copy(hold = mode)) }
            }
            item {
                Text(
                    stringResource(if (notificationAccess) R.string.settings_hold_how else R.string.settings_hold_needs_access),
                    Modifier.padding(top = 10.dp),
                    color = theme.colors.muted,
                )
            }

            // W-16
            item {
                StateRow(stringResource(R.string.settings_quiet), settings.quiet?.let { hoursText(it) } ?: stringResource(R.string.setting_off), attention = false, glyph = Glyph.Moon) {
                    choosingQuiet = !choosingQuiet
                }
            }
            if (choosingQuiet) {
                item { Choice(stringResource(R.string.setting_off), chosen = settings.quiet == null) { onChange(settings.copy(quiet = null)) } }
                item { Choice(stringResource(R.string.setting_on), chosen = settings.quiet != null) { onChange(settings.copy(quiet = settings.quiet ?: Hours(22, 7))) } }
                settings.quiet?.let { quiet -> item { HoursRows(quiet) { onChange(settings.copy(quiet = it)) } } }
                item { Text(stringResource(R.string.settings_quiet_how), Modifier.padding(vertical = 10.dp), color = theme.colors.muted) }
            }

            // W-17: people chosen from People
            items(settings.peopleThrough.sorted(), key = { "person:$it" }) { id ->
                val label = names[id] ?: stringResource(R.string.unknown_contact)
                Entry(stringResource(R.string.hold_never_row, label), label) { onChange(settings.copy(peopleThrough = settings.peopleThrough - id)) }
            }

            // R-11: people chosen from People
            items(settings.chatsOnRest.sorted(), key = { "chats:$it" }) { id ->
                val label = names[id] ?: stringResource(R.string.unknown_contact)
                Entry(stringResource(R.string.chats_on_rest_row, label), label) { onChange(settings.copy(chatsOnRest = settings.chatsOnRest - id)) }
            }

            // W-15: apps chosen from Waiting; here they can only be seen and removed.
            items(settings.letThrough.sorted(), key = { "through:$it" }) { name ->
                val label = apps.firstOrNull { it.component.packageName == name }?.name ?: name
                Entry(stringResource(R.string.hold_never_row, label), label) { onChange(settings.copy(letThrough = settings.letThrough - name)) }
            }

            // P-25: what changes is said before anything is asked.
            item { Section(R.string.settings_texts, Glyph.Message) }
            item {
                var mine by remember { mutableStateOf(systemApps.isSmsApp) }
                LifecycleResumeEffect(systemApps) {
                    mine = systemApps.isSmsApp
                    onPauseOrDispose {}
                }
                if (mine) Explained(R.string.texts_is) {
                    val notify = rememberPermission(Manifest.permission.POST_NOTIFICATIONS, systemApps::openAppSettings)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notify.granted) {
                        QuietButton(stringResource(R.string.texts_allow_notices), glyph = Glyph.Shield, onClick = notify.request)
                    }
                    QuietButton(stringResource(R.string.texts_other_app), glyph = Glyph.Message) { systemApps.openDefaultApps() }
                } else Explained(R.string.texts_how) {
                    // What to do when Android refuses, only once it has been asked and this is still here.
                    var asked by rememberSaveable { mutableStateOf(false) }
                    QuietButton(stringResource(R.string.texts_make), glyph = Glyph.Message) { asked = true; onBecomeSmsApp() }
                    if (asked) {
                        Text(stringResource(R.string.reason_restricted_settings), color = theme.colors.muted)
                        QuietButton(stringResource(R.string.open_app_info), glyph = Glyph.Info, onClick = systemApps::openAppSettings)
                    }
                }
            }

            item { Section(R.string.settings_favourites, Glyph.Star) }
            item {
                Explained(R.string.settings_favourites_how) {
                    QuietButton(stringResource(R.string.open_contacts), glyph = Glyph.Person) { systemApps.openContacts() }
                }
            }

            // N-9
            item { Section(R.string.settings_profiles, Glyph.Briefcase) }
            item { Text(stringResource(R.string.settings_profiles_how), Modifier.padding(bottom = 10.dp), color = theme.colors.muted) }
            ProfileName.entries.forEach { name ->
                val profile = settings.profiles[name] ?: Profile.default(name)
                fun set(changed: Profile) = onChange(settings.copy(profiles = settings.profiles + (name to changed)))
                item(key = "profile:$name") {
                    StateRow(
                        stringResource(if (name == ProfileName.Work) R.string.profile_work else R.string.profile_evening),
                        if (profile.on) hoursText(profile.hours) else stringResource(R.string.setting_off),
                        attention = false,
                        glyph = if (name == ProfileName.Work) Glyph.Briefcase else Glyph.Sunset,
                    ) { choosingProfile = if (choosingProfile == name) null else name }
                }
                if (choosingProfile == name) item(key = "profileOpen:$name") {
                    Column {
                        Choice(stringResource(R.string.setting_off), chosen = !profile.on) { set(profile.copy(on = false)) }
                        Choice(stringResource(R.string.setting_on), chosen = profile.on) { set(profile.copy(on = true)) }
                        HoursRows(profile.hours) { set(profile.copy(hours = it)) }
                        Choice(stringResource(R.string.profile_weekdays), chosen = profile.weekdays) { set(profile.copy(weekdays = true)) }
                        Choice(stringResource(R.string.profile_every_day), chosen = !profile.weekdays) { set(profile.copy(weekdays = false)) }
                        Explained(R.string.profile_take_how) {
                            QuietButton(stringResource(R.string.profile_take), glyph = Glyph.Download) {
                                set(profile.copy(on = true, theme = settings.theme.name, hold = settings.hold, hidden = settings.hidden))
                            }
                        }
                        Text(
                            stringResource(R.string.profile_has, profile.theme ?: stringResource(R.string.dark_theme_same), stringResource(holdLabel(profile.hold)), profile.hidden.size),
                            Modifier.padding(bottom = 12.dp),
                            style = theme.type.label,
                            color = theme.colors.muted,
                        )
                    }
                }
            }

            // N-8
            item { Section(R.string.settings_file, Glyph.Download) }
            item {
                Explained(R.string.settings_file_how) {
                    QuietButton(stringResource(R.string.settings_save), glyph = Glyph.Download, onClick = onSave)
                    QuietButton(stringResource(R.string.settings_read_back), glyph = Glyph.Upload, onClick = onRead)
                }
            }

            // U-1: the installed version and the release page. No update is downloaded here.
            item { Section(R.string.settings_about, Glyph.Info) }
            item {
                Explained(R.string.settings_about_how) {
                    val context = LocalContext.current
                    val packageInfo = remember { context.packageManager.getPackageInfo(context.packageName, 0) }
                    Text(stringResource(R.string.settings_version, packageInfo.versionName.orEmpty(), packageInfo.longVersionCode))
                    QuietButton(stringResource(R.string.check_for_updates), glyph = Glyph.Download) { systemApps.openReleases() }
                    // U-2: the last fault report goes to the clipboard first, for the user to paste or not.
                    QuietButton(stringResource(R.string.report_problem), glyph = Glyph.Globe) {
                        CrashGuard.lastReport(context)?.let { copyText(context, it) }
                        systemApps.openProblemReport()
                    }
                }
            }

            // L-5: the escape route again.
            item { Section(R.string.settings_home_app, Glyph.Home) }
            item {
                Explained(R.string.settings_home_app_how) {
                    QuietButton(stringResource(R.string.open_home_app_settings), glyph = Glyph.Home, onClick = systemApps::openHomeSettings)
                    QuietButton(stringResource(R.string.open_system_settings), glyph = Glyph.Device, onClick = systemApps::openSystemSettings)
                }
            }

            item { Section(R.string.settings_permissions, Glyph.Shield) }
            items(permissions) { (label, permission, glyph) -> PermissionRow(label, permission, glyph, systemApps::openAppSettings) }
            item {
                StateRow(
                    stringResource(R.string.permission_notifications),
                    stringResource(if (notificationAccess) R.string.permission_allowed else R.string.permission_not_allowed),
                    attention = !notificationAccess,
                    glyph = Glyph.Bell,
                    onClick = systemApps::openNotificationAccess,
                )
            }
            item { Box(Modifier.padding(bottom = 24.dp)) { Rule() } }
        }
    }
}

private val permissions = listOf(
    Triple(R.string.permission_contacts, Manifest.permission.READ_CONTACTS, Glyph.Person),
    Triple(R.string.permission_call_log, Manifest.permission.READ_CALL_LOG, Glyph.History),
    Triple(R.string.permission_read_sms, Manifest.permission.READ_SMS, Glyph.Message),
    Triple(R.string.permission_send_sms, Manifest.permission.SEND_SMS, Glyph.Send),
    Triple(R.string.permission_call, Manifest.permission.CALL_PHONE, Glyph.Phone),
    Triple(R.string.permission_calendar, Manifest.permission.READ_CALENDAR, Glyph.Calendar),
    Triple(R.string.permission_sim, Manifest.permission.READ_PHONE_STATE, Glyph.Sim),
)

internal fun themeLabel(name: ThemeName): Int = when (name) {
    ThemeName.Serif -> R.string.theme_serif
    ThemeName.Classic -> R.string.theme_classic
    ThemeName.Mono -> R.string.theme_mono
    ThemeName.Ink -> R.string.theme_ink
    ThemeName.Blocks -> R.string.theme_blocks
    ThemeName.Ticket -> R.string.theme_ticket
    ThemeName.Plain -> R.string.theme_plain
    ThemeName.Garden -> R.string.theme_garden
    ThemeName.Clear -> R.string.theme_clear
    ThemeName.Bloom -> R.string.theme_bloom
    ThemeName.Colours -> R.string.theme_colours
    ThemeName.Schematic -> R.string.theme_schematic
    ThemeName.Slate -> R.string.theme_slate
    ThemeName.Signal -> R.string.theme_signal
}

@Composable
private fun hoursText(hours: Hours): String = stringResource(R.string.hours, hourText(hours.from), hourText(hours.to))

/** An hour of the day as the phone writes times. */
@Composable
private fun hourText(hour: Int): String =
    DateFormat.getTimeFormat(LocalContext.current).format(Date.from(LocalDate.now().atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant()))

/** When a stretch starts and ends. Each tap moves it on by an hour. */
@Composable
private fun HoursRows(hours: Hours, onChange: (Hours) -> Unit) = Column {
    StateRow(stringResource(R.string.hours_from), hourText(hours.from), attention = false, glyph = Glyph.Clock) { onChange(hours.copy(from = (hours.from + 1) % 24)) }
    StateRow(stringResource(R.string.hours_to), hourText(hours.to), attention = false, glyph = Glyph.Clock) { onChange(hours.copy(to = (hours.to + 1) % 24)) }
}

private fun holdLabel(mode: HoldMode): Int = when (mode) {
    HoldMode.Off -> R.string.hold_off
    HoldMode.Hourly -> R.string.hold_hourly
    HoldMode.ThreeHourly -> R.string.hold_three_hourly
}

private fun toneLabel(lock: ToneLock): Int = when (lock) {
    ToneLock.FollowTime -> R.string.tone_follow
    ToneLock.Dawn -> R.string.tone_dawn
    ToneLock.Day -> R.string.tone_day
    ToneLock.Dusk -> R.string.tone_dusk
    ToneLock.Night -> R.string.tone_night
}

@Composable
private fun Section(title: Int, glyph: Glyph) {
    val theme = OneTheme.current
    Row(
        Modifier.padding(top = 28.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(glyph, theme.colors.muted, size = iconSize(theme.type.label))
        Text(stringResource(title), Modifier.asHeading(), style = theme.type.label, color = theme.colors.muted)
    }
}

/** One option in a set. The chosen one says so in words, not by colour alone. */
@Composable
private fun Choice(label: String, chosen: Boolean, preview: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    val theme = OneTheme.current
    Rule()
    Row(
        Modifier.fillMaxWidth().selectable(selected = chosen, role = Role.RadioButton, onClick = onClick).heightIn(min = 56.dp).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        preview?.invoke()
        Text(label, Modifier.weight(1f), style = theme.type.item)
        if (chosen) Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Glyph(Glyph.Check, theme.colors.accent, size = iconSize(theme.type.label))
            Text(stringResource(R.string.settings_chosen), style = theme.type.label, color = theme.colors.accent)
        }
    }
}

/** A small swatch of a theme: its ground, its type and its accent. Decorative, the name is beside it. */
@Composable
private fun ThemePreview(name: ThemeName, toneLock: ToneLock, now: LocalDateTime) {
    val preview = themeFor(name, toneLock, now, phoneColours())
    val here = OneTheme.current
    // Grows with the font size, so the sample letters never run into the accent dot.
    Row(
        Modifier
            .widthIn(min = 64.dp)
            .heightIn(min = 44.dp)
            .clip(preview.shape.iconTile)
            .background(preview.colors.ground)
            .border(here.shape.rule.coerceAtLeast(1.dp), here.colors.line, preview.shape.iconTile)
            .padding(horizontal = 10.dp)
            .clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Aa", style = preview.type.item, color = preview.colors.ink)
        Box(Modifier.size(12.dp).clip(preview.shape.control).background(preview.colors.accent))
    }
}

/** Two fields and Add. Add does nothing until both are filled in; a single word goes in the first. */
@Composable
private fun PairEditor(how: Int, firstHint: Int, secondHint: Int, secondType: KeyboardType, onAdd: (String, String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(how), color = OneTheme.current.colors.muted)
        Field(first, { first = it.trimStart() }, stringResource(firstHint), Modifier.fillMaxWidth())
        Field(second, { second = it }, stringResource(secondHint), Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = secondType))
        QuietButton(stringResource(R.string.add_entry), glyph = Glyph.Plus) {
            val key = first.trim()
            if (key.isNotEmpty() && ' ' !in key && second.isNotBlank()) {
                onAdd(key, second.trim())
                first = ""
                second = ""
            }
        }
    }
}

/** One saved entry, with a button that removes it. */
@Composable
private fun Entry(label: String, name: String, onRemove: () -> Unit) {
    Rule()
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), maxLines = 2)
        QuietButton(stringResource(R.string.remove_entry, name), glyph = Glyph.Bin, onClick = onRemove)
    }
}

@Composable
private fun Explained(text: Int, actions: @Composable () -> Unit) {
    Rule()
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(text), color = OneTheme.current.colors.muted)
        actions()
    }
}

/** A permission and whether it is held. Tapping one that is not held asks for it (L-6). */
@Composable
private fun PermissionRow(label: Int, permission: String, glyph: Glyph, onOpenAppSettings: () -> Unit) {
    val state = rememberPermission(permission, onOpenAppSettings)
    StateRow(
        stringResource(label),
        stringResource(if (state.granted) R.string.permission_allowed else R.string.permission_not_allowed),
        attention = !state.granted,
        glyph = glyph,
        onClick = if (state.granted) onOpenAppSettings else state.request)
}

@Composable
private fun StateRow(label: String, value: String, attention: Boolean, glyph: Glyph, onClick: () -> Unit) {
    val theme = OneTheme.current
    Rule()
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (roomForIcons()) Glyph(glyph, theme.colors.ink, size = iconSize(theme.type.body))
        Text(label, Modifier.weight(1f), maxLines = 3)
        Text(value, Modifier.widthIn(max = 120.dp), style = theme.type.label.copy(textAlign = TextAlign.End), color = if (attention) theme.colors.attention else theme.colors.muted, maxLines = 2)
        RowChevron()
    }
}
