package dev.oneos.launcher

import android.content.pm.LauncherApps
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.data.at
import dev.oneos.launcher.ui.ButtonRow
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.PrimaryButton
import dev.oneos.launcher.ui.QuietButton
import dev.oneos.launcher.ui.asHeading
import dev.oneos.launcher.ui.theme.LocalOneTheme
import dev.oneos.launcher.ui.theme.Text
import dev.oneos.launcher.ui.theme.phoneColours
import dev.oneos.launcher.ui.theme.themeFor
import java.time.LocalDateTime

/** T-50: Android asks the home app before another app adds a shortcut, such as a web app. Nothing is added without the tap. */
class PinActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = try {
            getSystemService(LauncherApps::class.java).getPinItemRequest(intent)
        } catch (e: RuntimeException) {
            null // anyone may open this
        }
        val info = request?.takeIf { it.isValid && it.requestType == LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT }?.shortcutInfo
        if (info == null) return finish()
        val name = (info.shortLabel ?: info.longLabel ?: "").toString()
        val from = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(info.`package`, 0)).toString()
        } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
            info.`package`
        }
        enableEdgeToEdge()
        setContent {
            val stored = (application as OneOsApplication).settings.settings.collectAsStateWithLifecycle().value ?: return@setContent
            val now = LocalDateTime.now()
            val settings = stored.at(now)
            val theme = themeFor(if (isSystemInDarkTheme()) settings.darkTheme ?: settings.theme else settings.theme, settings.toneLock, now, phoneColours())
            CompositionLocalProvider(LocalOneTheme provides theme) {
                Column(
                    Modifier.fillMaxSize().background(theme.colors.ground).safeDrawingPadding().padding(theme.shape.screenPadding),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(name, Modifier.asHeading(), style = theme.type.title.copy(textAlign = TextAlign.Center), maxLines = 3)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.pin_from, from), color = theme.colors.muted, style = theme.type.body.copy(textAlign = TextAlign.Center))
                    Spacer(Modifier.height(40.dp))
                    ButtonRow {
                        QuietButton(stringResource(R.string.pause_not_now)) { finish() }
                        PrimaryButton(stringResource(R.string.pin_add), glyph = Glyph.Plus) {
                            runCatching { request.accept() }
                            finish()
                        }
                    }
                }
            }
        }
    }
}
