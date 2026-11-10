package dev.oneos.launcher

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.ui.rest.RestScreen

class LauncherActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val systemApps = SystemApps(this)
        setContent {
            BackHandler {} // L-4: Back on the resting screen does nothing.
            RestScreen(
                onOpenHomeSettings = systemApps::openHomeSettings,
                onOpenSystemSettings = systemApps::openSystemSettings,
            )
        }
    }
}
