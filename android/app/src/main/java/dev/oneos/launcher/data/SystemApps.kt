package dev.oneos.launcher.data

import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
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

    /** Opens the phone's own camera app in photo mode (C-1). False if there is none (C-3). */
    fun openCamera(): Boolean = start(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)

    /**
     * The system dialog that offers OneOS as the home app (L-2), or null if it already is.
     * shortcut: Android 9 has no such dialog, so there the user goes through "Home app settings".
     */
    fun homeRoleRequest(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val roles = context.getSystemService(RoleManager::class.java)
        if (!roles.isRoleAvailable(RoleManager.ROLE_HOME) || roles.isRoleHeld(RoleManager.ROLE_HOME)) return null
        return roles.createRequestRoleIntent(RoleManager.ROLE_HOME)
    }

    private fun start(action: String): Boolean = try {
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    }
}
