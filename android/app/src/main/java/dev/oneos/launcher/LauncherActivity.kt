package dev.oneos.launcher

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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.GestureHost
import dev.oneos.launcher.ui.GestureHostState
import dev.oneos.launcher.ui.currentMinute
import dev.oneos.launcher.ui.theme.LocalOneTheme
import dev.oneos.launcher.ui.theme.themeFor
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.ui.people.PeopleViewModel
import dev.oneos.launcher.ui.rest.RestViewModel
import dev.oneos.launcher.ui.waiting.WaitingViewModel
import dev.oneos.launcher.ui.type.TypeViewModel

class LauncherActivity : ComponentActivity() {

    private val host = GestureHostState()
    private val askForHomeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as OneOsApplication
        val systemApps = app.systemApps
        // N-6: if Settle keeps crashing, show a plain screen with the escape route and nothing else.
        if (CrashGuard.keepsCrashing(this)) {
            CrashGuard.showPlainScreen(this, systemApps)
            return
        }
        // L-2. No "already asked" flag is kept: without the home role the launcher is only ever opened on purpose.
        if (savedInstanceState == null) systemApps.homeRoleRequest()?.let(askForHomeRole::launch)

        setContent {
            // Nothing is drawn for the few milliseconds before the stored settings are read.
            val settings = app.settings.settings.collectAsStateWithLifecycle().value ?: return@setContent
            val now = currentMinute()
            val current = themeFor(settings.theme, settings.toneLock, now)
            // The same theme object until the theme or tone really changes, so nothing recomposes each minute.
            val theme = remember(current.name, current.colors) { current }
            // Status and navigation bar icons must stay readable on the theme's ground.
            SideEffect {
                val lightGround = theme.colors.ground.luminance() > 0.5f
                WindowCompat.getInsetsController(window, window.decorView).run {
                    isAppearanceLightStatusBars = lightGround
                    isAppearanceLightNavigationBars = lightGround
                }
            }
            // The window's own background, seen behind the keyboard as it slides and under the system bars.
            // With the wallpaper on (TH-10), the window lets Android's wallpaper show through instead.
            SideEffect {
                window.decorView.setBackgroundColor((if (settings.wallpaper) Color.Transparent else theme.colors.ground).toArgb())
            }
            val sims by app.sims.sims.collectAsStateWithLifecycle(Sims())
            val typeViewModel = viewModel {
                TypeViewModel(app.apps, app.contacts, app.calendar, app.callLog, app.sms, app.torch, app.systemApps, app.usage, app.settings)
            }
            val peopleViewModel = viewModel { PeopleViewModel(app.contacts, app.callLog, app.sms, app.seen, app.unanswered) }
            val restViewModel = viewModel { RestViewModel(app.unanswered, app.calendar, app.callLog, app.systemApps) }
            val waitingViewModel = viewModel {
                WaitingViewModel(app.unanswered, app.notifications, app.callLog, app.sms, app.seen, app.torch)
            }
            // TH-1: a new theme, or a new Serif tone, fades in over about 200 ms with no restart.
            Crossfade(theme, animationSpec = tween(200), label = "theme") { shown ->
                CompositionLocalProvider(
                    LocalOneTheme provides shown,
                    LocalSims provides sims,
                    LocalIndication provides remember(shown) { PressAndFocus(shown.colors.ink, shown.colors.ground) },
                ) {
                    // On a tablet or an unfolded phone the screens keep a phone's width, in the middle.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.widthIn(max = 600.dp).fillMaxHeight().clipToBounds()) {
                    GestureHost(
                        state = host,
                        now = now,
                        typeViewModel = typeViewModel,
                        peopleViewModel = peopleViewModel,
                        restViewModel = restViewModel,
                        waitingViewModel = waitingViewModel,
                        systemApps = systemApps,
                        settings = settings,
                        onSettingsChange = app.settings::set,
                    )
                    }
                    }
                }
            }
        }
    }

    // L-3: Home pressed while the launcher is already in front.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        host.destination = Destination.Rest
        host.settingsOpen = false
        host.menu = null
    }

    // A permission may have been given or taken away while the launcher was behind something else.
    override fun onResume() {
        super.onResume()
        (application as OneOsApplication).resumes.value++
    }

    // A permission given without a dialog (one from a group already allowed) brings no resume, so tick here too.
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        (application as OneOsApplication).resumes.value++
    }

    // L-3, C-2: coming back from another app always lands on rest.
    override fun onStop() {
        super.onStop()
        host.reset()
    }
}
