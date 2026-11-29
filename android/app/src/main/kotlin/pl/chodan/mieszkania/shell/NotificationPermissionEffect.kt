package pl.chodan.mieszkania.shell

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Asks for the notification permission when [shouldAsk] is true; before Android 13 there is nothing to ask for. The
 * answer is not used: without the permission the system drops the notifications itself.
 */
@Composable
fun NotificationPermissionEffect(shouldAsk: Boolean, onAsked: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(shouldAsk) {
        if (shouldAsk) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            onAsked()
        }
    }
}
