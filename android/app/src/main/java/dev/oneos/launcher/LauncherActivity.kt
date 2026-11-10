package dev.oneos.launcher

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
import dev.oneos.launcher.ui.theme.SerifTone
import dev.oneos.launcher.ui.theme.serif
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
        // L-2. No "already asked" flag is kept: without the home role the launcher is only ever opened on purpose.
        if (savedInstanceState == null) systemApps.homeRoleRequest()?.let(askForHomeRole::launch)

        setContent {
            val now = currentMinute()
            val tone = SerifTone.at(now.hour)
            val theme = remember(tone) { serif(tone) }
            // Status and navigation bar icons must stay readable on the theme's ground.
            SideEffect {
                val lightGround = theme.colors.ground.luminance() > 0.5f
                WindowCompat.getInsetsController(window, window.decorView).run {
                    isAppearanceLightStatusBars = lightGround
                    isAppearanceLightNavigationBars = lightGround
                }
            }
            val typeViewModel = viewModel {
                TypeViewModel(app.apps, app.contacts, app.calendar, app.callLog, app.torch, app.systemApps)
            }
            val peopleViewModel = viewModel { PeopleViewModel(app.contacts, app.callLog, app.sms, app.seen) }
            val restViewModel = viewModel { RestViewModel(app.unanswered, app.calendar, app.callLog, app.systemApps) }
            val waitingViewModel = viewModel {
                WaitingViewModel(app.unanswered, app.notifications, app.callLog, app.sms, app.seen)
            }
            CompositionLocalProvider(LocalOneTheme provides theme) {
                GestureHost(
                    state = host,
                    now = now,
                    typeViewModel = typeViewModel,
                    peopleViewModel = peopleViewModel,
                    restViewModel = restViewModel,
                    waitingViewModel = waitingViewModel,
                    systemApps = systemApps,
                )
            }
        }
    }

    // L-3: Home pressed while the launcher is already in front.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        host.destination = Destination.Rest
    }

    // A permission may have been given or taken away while the launcher was behind something else.
    override fun onResume() {
        super.onResume()
        (application as OneOsApplication).resumes.value++
    }

    // L-3, C-2: coming back from another app always lands on rest.
    override fun onStop() {
        super.onStop()
        host.reset()
    }
}
