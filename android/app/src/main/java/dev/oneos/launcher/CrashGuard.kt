package dev.oneos.launcher

import android.app.Activity
import android.content.Context
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dev.oneos.launcher.data.SystemApps

/**
 * Keeps the phone from being left without a usable home screen (N-6, safety rule 5).
 *
 * A crash kills the process and Android starts the launcher again, which lands on rest. That covers
 * a crash in one screen. If Settle crashes twice within a minute, the next start shows a plain
 * screen instead, built from Android's own views with none of Settle's screens, themes or data,
 * so whatever is crashing cannot take it down. It offers the escape route (L-5) and a way to try again.
 *
 * Only a time and a count are stored. The crash itself is left to Android's normal handling.
 */
object CrashGuard {

    private const val WINDOW_MS = 60_000L
    private const val LAST = "last"
    private const val COUNT = "count"

    private fun preferences(context: Context) = context.getSharedPreferences("crashes", Context.MODE_PRIVATE)

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val preferences = preferences(context)
            val now = System.currentTimeMillis()
            val recent = now - preferences.getLong(LAST, 0) < WINDOW_MS
            // commit, not apply: the process is about to die.
            preferences.edit().putLong(LAST, now).putInt(COUNT, if (recent) preferences.getInt(COUNT, 0) + 1 else 1).commit()
            previous?.uncaughtException(thread, error)
        }
    }

    /**
     * shortcut: this reads a two-value preferences file on the main thread, because the choice of
     * screen has to be made before anything else is drawn.
     */
    fun keepsCrashing(context: Context): Boolean {
        val preferences = preferences(context)
        return preferences.getInt(COUNT, 0) >= 2 && System.currentTimeMillis() - preferences.getLong(LAST, 0) < WINDOW_MS
    }

    /** The plain screen. Returns after setting it as the activity's content. */
    fun showPlainScreen(activity: Activity, systemApps: SystemApps) {
        val pad = (24 * activity.resources.displayMetrics.density).toInt()
        fun button(text: Int, onClick: () -> Unit) = Button(activity).apply {
            setText(text)
            isAllCaps = false
            setOnClickListener { onClick() }
        }
        activity.setContentView(
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                // Side padding only matters here. The content is centred, well clear of the system bars.
                setPadding(pad, pad, pad, pad)
                addView(TextView(activity).apply {
                    setText(R.string.crash_explanation)
                    textSize = 18f
                    setPadding(0, 0, 0, pad)
                })
                addView(button(R.string.crash_try_again) {
                    preferences(activity).edit().clear().apply()
                    activity.recreate()
                })
                addView(button(R.string.open_home_app_settings, systemApps::openHomeSettings))
                addView(button(R.string.open_system_settings, systemApps::openSystemSettings))
            },
        )
    }
}
