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
import dev.oneos.launcher.data.AndroidAppsRepository
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.GestureHost
import dev.oneos.launcher.ui.GestureHostState
import dev.oneos.launcher.ui.currentMinute
import dev.oneos.launcher.ui.theme.LocalOneTheme
import dev.oneos.launcher.ui.theme.SerifTone
import dev.oneos.launcher.ui.theme.serif
import dev.oneos.launcher.ui.type.TypeViewModel

class LauncherActivity : ComponentActivity() {

    private val host = GestureHostState()
    private val askForHomeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val systemApps = SystemApps(this)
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
            val typeViewModel = viewModel { TypeViewModel(AndroidAppsRepository(applicationContext)) }
            CompositionLocalProvider(LocalOneTheme provides theme) {
                GestureHost(
                    state = host,
                    now = now,
                    typeViewModel = typeViewModel,
                    onOpenCamera = systemApps::openCamera,
                    onOpenHomeSettings = systemApps::openHomeSettings,
                    onOpenSystemSettings = systemApps::openSystemSettings,
                )
            }
        }
    }

    // L-3: Home pressed while the launcher is already in front.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        host.destination = Destination.Rest
    }

    // L-3, C-2: coming back from another app always lands on rest.
    override fun onStop() {
        super.onStop()
        host.reset()
    }
}
