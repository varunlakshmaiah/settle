package dev.oneos.launcher.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.Settings

/** The only code that launches another app to do a job. */
class SystemApps(private val context: Context) {

    /** The escape route (L-5). Falls back to system settings if the phone has no home-app page. */
    fun openHomeSettings() {
        if (!start(Settings.ACTION_HOME_SETTINGS)) openSystemSettings()
    }

    fun openSystemSettings() {
        start(Settings.ACTION_SETTINGS)
    }

    private fun start(action: String): Boolean = try {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
