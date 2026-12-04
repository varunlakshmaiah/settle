package dev.oneos.launcher

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterNotNull
import android.os.SystemClock
import dev.oneos.launcher.service.textTo
import android.content.pm.ActivityInfo
import dev.oneos.launcher.data.AndroidSpeech
import android.speech.RecognizerIntent
import dev.oneos.launcher.data.at
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import dev.oneos.launcher.data.SettingsFile
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.isSystemInDarkTheme
import android.net.Uri
import android.widget.Toast
import android.content.ActivityNotFoundException
import androidx.compose.runtime.getValue
import dev.oneos.launcher.domain.Sims
import dev.oneos.launcher.ui.LocalSims
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import dev.oneos.launcher.ui.PressAndFocus
import androidx.compose.foundation.LocalIndication
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.GestureHost
import dev.oneos.launcher.ui.GestureHostState
import dev.oneos.launcher.ui.currentMinute
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.ToneLock
import dev.oneos.launcher.ui.theme.LocalOneTheme
import dev.oneos.launcher.ui.theme.phoneColours
import dev.oneos.launcher.ui.theme.themeFor
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.ui.people.PeopleViewModel
import dev.oneos.launcher.ui.rest.RestViewModel
import dev.oneos.launcher.ui.waiting.WaitingViewModel
import dev.oneos.launcher.ui.type.TypeViewModel
import dev.oneos.launcher.data.WidgetOffer
import dev.oneos.launcher.domain.PlacedWidget

class LauncherActivity : ComponentActivity() {

    private val host = GestureHostState()
    private var drawnOnce = false
    // P-25. Refused, Settle leaves Android's list of SMS apps again. Only on Android's own answer: for a moment after
    // "yes" Android still names the old app, and leaving the list then would give the role straight back.
    private val askForSms = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val systemApps = (application as OneOsApplication).systemApps
        when {
            it.resultCode == RESULT_OK -> Unit
            // Answered before anyone could: "Don't ask again" was chosen once. Then it is chosen in Android's own list.
            SystemClock.elapsedRealtime() - askedForSms < 700 -> {
                Toast.makeText(this, R.string.texts_choose_there, Toast.LENGTH_LONG).show()
                systemApps.openDefaultApps()
            }
            else -> systemApps.offersSms = false
        }
    }
    private var askedForSms = 0L

    private fun becomeSmsApp() {
        val systemApps = (application as OneOsApplication).systemApps
        systemApps.offersSms = true
        askedForSms = SystemClock.elapsedRealtime()
        try {
            systemApps.smsRoleRequest()?.let(askForSms::launch) ?: run { systemApps.offersSms = false }
        } catch (e: ActivityNotFoundException) {
            systemApps.offersSms = false
        }
    }

    private val askForHomeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    // WG-2: the widget being added, between Android's bind dialog and the widget's own setup screen.
    // Kept across the activity being recreated, so a cancelled add never leaves an id behind.
    private var adding: PlacedWidget? = null
    private val askToBind = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) orCancelAdd(::afterBind) else cancelAdd()
    }

    /** Adds [offer] to the Widgets screen, after Android's dialog and the widget's setup screen if it has them. */
    fun addWidget(offer: WidgetOffer) {
        val widgets = (application as OneOsApplication).widgets
        val id = widgets.allocate()
        adding = PlacedWidget(id, offer.minHeightDp)
        orCancelAdd {
            if (widgets.bindIfAllowed(id, offer.provider)) afterBind() else askToBind.launch(widgets.bindIntent(id, offer.provider))
        }
    }

    private fun afterBind() {
        val widget = adding ?: return
        val widgets = (application as OneOsApplication).widgets
        if (widgets.needsSetup(widget.id)) widgets.startSetup(this, widget.id, SETUP_REQUEST) else placeWidget()
    }

    // N-8. Here and not in the settings screen, which closes while Android's file chooser is in front.
    private val saveTo = registerForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri -> uri?.let(::saveSettings) }
    private val readFrom = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(::readSettings) }

    // T-48, on a phone that cannot listen by itself. The words come back as if typed.
    private val speak = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { (application as OneOsApplication).spoken.value = it }
    }
    private val speech by lazy {
        AndroidSpeech(this) {
            try {
                speak.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
                true
            } catch (e: ActivityNotFoundException) {
                false
            }
        }
    }

    private fun choose(open: () -> Unit) = try {
        open()
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_file_chooser, Toast.LENGTH_LONG).show()
    }

    private fun saveSettings(uri: Uri) {
        val current = (application as OneOsApplication).settings.settings.value ?: return
        lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { contentResolver.openOutputStream(uri, "wt")!!.use { it.write(SettingsFile.write(current).toByteArray()) } }.isSuccess
            }
            Toast.makeText(this@LauncherActivity, if (saved) R.string.settings_saved else R.string.settings_not_saved, Toast.LENGTH_LONG).show()
        }
    }

    private fun readSettings(uri: Uri) {
        val store = (application as OneOsApplication).settings
        lifecycleScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { contentResolver.openInputStream(uri)!!.use { it.reader().readText().take(1_000_000) } }.getOrNull()
            }
            val read = text?.let { store.settings.value?.let { now -> SettingsFile.read(it, now) } }
            read?.let(store::set)
            Toast.makeText(this@LauncherActivity, if (read != null) R.string.settings_read else R.string.settings_not_read, Toast.LENGTH_LONG).show()
        }
    }

    private fun placeWidget() {
        val widget = adding ?: return
        val store = (application as OneOsApplication).settings
        // Android may have made Settle again behind the widget's setup screen, and the settings be on their way.
        lifecycleScope.launch {
            val now = store.settings.filterNotNull().first()
            adding = null
            store.set(now.copy(widgets = now.widgets + widget))
        }
    }

    // A widget's setup screen can be missing or closed to other apps. Then nothing is added (WG-2).
    private fun orCancelAdd(step: () -> Unit) {
        try {
            step()
        } catch (e: ActivityNotFoundException) {
            couldNotAdd()
        } catch (e: SecurityException) {
            couldNotAdd()
        }
    }

    private fun couldNotAdd() {
        cancelAdd()
        Toast.makeText(this, R.string.widgets_not_added, Toast.LENGTH_LONG).show()
    }

    private fun cancelAdd() {
        adding?.let { (application as OneOsApplication).widgets.discard(it.id) }
        adding = null
    }

    // The widget's setup screen is started by Android's widget host, which only reports back here.
    @Deprecated("The widget host starts its setup screen with startIntentSenderForResult.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SETUP_REQUEST) if (resultCode == RESULT_OK) placeWidget() else cancelAdd()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        adding?.let { outState.putIntArray(ADDING, intArrayOf(it.id, it.heightDp)) }
    }

    override fun onStart() {
        super.onStart()
        val app = application as OneOsApplication
        if (app.front.onStart()) app.widgets.startListening()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getIntArray(ADDING)?.let { adding = PlacedWidget(it[0], it[1]) }
        // Not on one made again from what Android kept, which can be handed the same share twice.
        if (savedInstanceState == null) takeShared(intent)
        enableEdgeToEdge()
        val app = application as OneOsApplication
        val systemApps = app.systemApps
        // N-6: if Settle keeps crashing, show a plain screen with the escape route and nothing else.
        if (CrashGuard.keepsCrashing(this)) {
            CrashGuard.showPlainScreen(this, systemApps)
            return
        }
        // P-25: another app was chosen since, so Settle leaves the list of SMS apps.
        if (savedInstanceState == null && systemApps.offersSms && !systemApps.isSmsApp) systemApps.offersSms = false
        // L-2. No "already asked" flag is kept: without the home role the launcher is only ever opened on purpose.
        // A phone with no such dialog must still get its home screen (N-6).
        if (savedInstanceState == null) systemApps.homeRoleRequest()?.let { request ->
            try { askForHomeRole.launch(request) } catch (e: ActivityNotFoundException) { systemApps.openHomeSettings() }
        }

        setContent {
            // Nothing is drawn for the few milliseconds before the stored settings are read.
            val stored = app.settings.settings.collectAsStateWithLifecycle().value ?: return@setContent
            val now = currentMinute()
            // N-9: with the profile of this hour laid over them. Only for showing: changes are made to what is stored.
            val settings = stored.at(now)
            // TH-12: another theme while Android's dark theme is on, if one was chosen.
            val name = if (isSystemInDarkTheme()) settings.darkTheme ?: settings.theme else settings.theme
            val phone = phoneColours()
            val hour = if (name == ThemeName.Serif && settings.toneLock == ToneLock.FollowTime) now.hour else 0
            // The same theme object until the theme or tone really changes, so nothing recomposes each minute.
            val theme = remember(name, settings.toneLock, hour, phone) { themeFor(name, settings.toneLock, now, phone) }
            // N-11. The manifest keeps it upright until this is asked for.
            LaunchedEffect(stored.rotate) {
                requestedOrientation = if (stored.rotate) ActivityInfo.SCREEN_ORIENTATION_USER else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            // Status and navigation bar icons must stay readable on the theme's ground.
            LaunchedEffect(theme.colors.ground) {
                val lightGround = theme.colors.ground.luminance() > 0.5f
                WindowCompat.getInsetsController(window, window.decorView).run {
                    isAppearanceLightStatusBars = lightGround
                    isAppearanceLightNavigationBars = lightGround
                }
            }
            // The window's own background, seen behind the keyboard as it slides and under the system bars.
            // With the wallpaper on (TH-10), the window lets Android's wallpaper show through instead.
            LaunchedEffect(settings.wallpaper, theme.colors.ground) {
                window.decorView.setBackgroundColor((if (settings.wallpaper) Color.Transparent else theme.colors.ground).toArgb())
            }
            val sims by app.sims.sims.collectAsStateWithLifecycle(Sims())
            val typeViewModel = viewModel {
                TypeViewModel(app.apps, app.contacts, app.calendar, app.callLog, app.sms, app.torch, app.systemApps, app.usage, app.settings)
            }
            val peopleViewModel = viewModel { PeopleViewModel(app.contacts, app.callLog, app.sms, app.seen, app.drafts, app.settings, app.unanswered) }
            val restViewModel = viewModel { RestViewModel(app.unanswered, app.contacts, app.calendar, app.callLog, app.systemApps, app.notifications, app.settings, app.sms.recent) }
            val waitingViewModel = viewModel {
                WaitingViewModel(app.unanswered, app.notifications, app.callLog, app.sms, app.seen, app.torch, app.settings, app.drafts, app.apps)
            }
            // TH-1: a new theme, or a new Serif tone, fades in over about 200 ms with no restart.
            // The screens themselves stay as they are, with their place and what is half typed.
            val fade = remember(theme) { Animatable(if (drawnOnce) 0f else 1f) }
            LaunchedEffect(theme) {
                drawnOnce = true
                fade.animateTo(1f, tween(200))
            }
            theme.let { shown ->
                CompositionLocalProvider(
                    LocalOneTheme provides shown,
                    LocalSims provides sims.copy(chosen = stored.simFor),
                    LocalIndication provides remember(shown) { PressAndFocus(shown.colors.ink, shown.colors.ground) },
                ) {
                    // On a very wide screen the whole stays this wide, in the middle. Lists keep a phone's width inside it.
                    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }, contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 1200.dp).fillMaxHeight().clipToBounds()) {
                    GestureHost(
                        state = host,
                        now = now,
                        typeViewModel = typeViewModel,
                        peopleViewModel = peopleViewModel,
                        restViewModel = restViewModel,
                        waitingViewModel = waitingViewModel,
                        systemApps = systemApps,
                        settings = stored,
                        onSettingsChange = app.settings::set,
                        widgets = app.widgets,
                        onAddWidget = ::addWidget,
                        shared = app.shared,
                        spoken = app.spoken,
                        textTo = app.textTo,
                        onBecomeSmsApp = ::becomeSmsApp,
                        speech = speech,
                        onSaveSettings = { choose { saveTo.launch("settle-settings.txt") } },
                        onReadSettings = { choose { readFrom.launch(arrayOf("*/*")) } },
                    )
                    }
                    }
                }
            }
        }
    }

    // L-3: Home pressed while the launcher is already in front.
    // P-22: any app may send this, so it only ever fills a draft, and not without end.
    private fun takeShared(intent: Intent) {
        val app = application as OneOsApplication
        when (intent.action) {
            Intent.ACTION_SEND -> sharedText(intent)?.let { app.shared.value = it }
            // P-31
            Intent.ACTION_SENDTO -> textTo(intent)?.let { app.textTo.value = it }
            else -> return
        }
        // Taken once: the same intent comes back when the activity is made again.
        intent.action = Intent.ACTION_MAIN
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        takeShared(intent)
        host.destination = Destination.Rest
        host.settingsOpen = false
        host.menu = null
        host.pause = null
    }

    // A permission may have been given or taken away while the launcher was behind something else.
    override fun onResume() {
        super.onResume()
        (application as OneOsApplication).front.resumes.value++
    }

    // A permission given without a dialog (one from a group already allowed) brings no resume, so tick here too.
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        (application as OneOsApplication).front.resumes.value++
    }

    // L-3, C-2: coming back from another app always lands on rest.
    override fun onStop() {
        super.onStop()
        val app = application as OneOsApplication
        if (app.front.onStop()) app.widgets.stopListening()
        host.reset()
    }

    private companion object {
        const val SETUP_REQUEST = 1
        const val ADDING = "adding"
    }
}

/**
 * The words another app sent, plain or styled. Null when there are none. Reading what any app may have put in can
 * throw, when it holds a kind of thing only that app knows.
 */
internal fun sharedText(intent: Intent): String? = try {
    intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()?.trim()?.take(2_000)?.ifEmpty { null }
} catch (e: RuntimeException) {
    null
}
