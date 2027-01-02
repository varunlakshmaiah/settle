package dev.oneos.launcher

import android.app.Activity
import android.content.Context
import android.os.Build
import android.util.TypedValue
import dev.oneos.launcher.domain.FaultReport
import dev.oneos.launcher.ui.copyText
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File
import dev.oneos.launcher.data.SystemApps

/**
 * Keeps the phone from being left without a usable home screen (N-6, safety rule 5).
 *
 * A crash kills the process and Android starts the launcher again, which lands on rest. That covers
 * a crash in one screen. If Settle crashes twice within a minute, the next start shows a plain
 * screen instead, built from Android's own views with none of Settle's screens, themes or data,
 * so whatever is crashing cannot take it down. It offers the escape route (L-5) and a way to try again.
 *
 * Only a time, a count and the last fault report (U-2) are stored. The report holds the kinds of error and the places in
 * Settle's code, never an error's message (rule 3). The crash itself is left to Android's normal handling.
 */
object CrashGuard {

    private const val WINDOW_MS = 60_000L
    private const val LAST = "last"
    private const val COUNT = "count"
    private const val REPORT = "report"

    private fun preferences(context: Context) = context.getSharedPreferences("crashes", Context.MODE_PRIVATE)

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val preferences = preferences(context)
            val now = System.currentTimeMillis()
            val recent = now - preferences.getLong(LAST, 0) < WINDOW_MS
            // commit, not apply: the process is about to die.
            val report = runCatching { FaultReport.of(error, about(context)) }.getOrNull()
            preferences.edit().putLong(LAST, now).putInt(COUNT, if (recent) preferences.getInt(COUNT, 0) + 1 else 1).putString(REPORT, report).commit()
            previous?.uncaughtException(thread, error)
        }
    }

    /**
     * The process that takes in texts (P-26) keeps its own report, and counts toward no plain screen: the launcher is not
     * in it. A plain file, because preferences one process has read do not see what another wrote.
     */
    fun installForTexts(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { textsReport(context).writeText(FaultReport.of(error, about(context) + ", taking in texts")) }
            previous?.uncaughtException(thread, error)
        }
    }

    private fun textsReport(context: Context) = File(context.filesDir, "texts-fault.txt")

    /** The version of Settle and of Android, and the phone's model: nothing about the person using it. */
    private fun about(context: Context): String {
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).let { "${it.versionName} (${it.longVersionCode})" } }.getOrDefault("?")
        return "Settle $version, Android ${Build.VERSION.RELEASE} (${Build.VERSION.SDK_INT}), ${Build.MANUFACTURER} ${Build.MODEL}"
    }

    /** U-2: the report from the last crash, and from the last in the texts process, or null if Settle has not crashed since it was installed. */
    fun lastReport(context: Context): String? =
        listOfNotNull(preferences(context).getString(REPORT, null), runCatching { textsReport(context).readText() }.getOrNull())
            .joinToString("\n\n").ifEmpty { null }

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
                // The window lets the wallpaper through (TH-10), and dark text on a dark wallpaper cannot be read.
                setBackgroundColor(TypedValue().also { activity.theme.resolveAttribute(android.R.attr.colorBackground, it, true) }.data)
                gravity = Gravity.CENTER_VERTICAL
                // Side padding only matters here. The content is centred, well clear of the system bars.
                setPadding(pad, pad, pad, pad)
                addView(TextView(activity).apply {
                    setText(R.string.crash_explanation)
                    textSize = 18f
                    setPadding(0, 0, 0, pad)
                })
                addView(button(R.string.crash_try_again) {
                    // The report stays, to be shared later from settings.
                    preferences(activity).edit().remove(COUNT).remove(LAST).apply()
                    activity.recreate()
                })
                addView(button(R.string.open_home_app_settings, systemApps::openHomeSettings))
                lastReport(activity)?.let { report -> addView(button(R.string.copy_fault_report) { copyText(activity, report) }) }
                addView(button(R.string.open_system_settings, systemApps::openSystemSettings))
            },
        )
    }
}
