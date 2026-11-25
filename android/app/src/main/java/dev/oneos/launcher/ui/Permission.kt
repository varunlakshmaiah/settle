package dev.oneos.launcher.ui

import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text

class Permission(val granted: Boolean, val request: () -> Unit)

/**
 * One runtime permission, asked for only when the user taps (L-6). If Android no longer shows its
 * dialog, asking opens the app's page in system settings, where the permission can still be given.
 */
@Composable
fun rememberPermission(permission: String, onOpenAppSettings: () -> Unit): Permission {
    val context = LocalContext.current
    val activity = LocalActivity.current
    fun held() = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(held()) }
    // The user may have changed it in system settings while away.
    LifecycleResumeEffect(permission) {
        granted = held()
        onPauseOrDispose {}
    }
    var couldExplainBefore by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        // shortcut: "no dialog was shown" is inferred from Android never offering to explain. Dismissing
        // the very first dialog without choosing looks the same and also opens settings.
        val canExplainNow = activity?.shouldShowRequestPermissionRationale(permission) == true
        if (!ok && !couldExplainBefore && !canExplainNow) onOpenAppSettings()
    }
    return Permission(granted) {
        couldExplainBefore = activity?.shouldShowRequestPermissionRationale(permission) == true
        launcher.launch(permission)
    }
}

/** Says in one line why a permission is needed, with a button that asks for it. */
@Composable
fun PermissionNotice(reason: Int, allow: Int, permission: Permission, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(reason), color = OneTheme.current.colors.muted)
        QuietButton(stringResource(allow), glyph = Glyph.Shield, onClick = permission.request)
    }
}
