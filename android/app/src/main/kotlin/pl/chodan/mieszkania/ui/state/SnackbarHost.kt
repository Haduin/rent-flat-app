package pl.chodan.mieszkania.ui.state

import android.content.res.Resources
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** The shell's one snackbar host, so screens show messages without depending on the shell. */
val LocalSnackbarHost = staticCompositionLocalOf<SnackbarHostState> { error("No snackbar host: the screen must be inside the shell") }

/** Shows each [UserMessage] from [messages] as a snackbar: the summary, then the detail on a second line. */
@Composable
fun CollectUserMessages(messages: Flow<UserMessage>) {
    val host = LocalSnackbarHost.current
    val resources = LocalResources.current
    LaunchedEffect(messages, host) {
        // Shown outside the effect's job: a message sent right before navigating away ("Zapisano", then the new
        // apartment's detail) would otherwise be dismissed as soon as this screen leaves the composition.
        messages.collect { message -> launch(NonCancellable) { host.showSnackbar(message.text(resources)) } }
    }
}

private fun UserMessage.text(resources: Resources): String =
    listOfNotNull(summary, detail).joinToString("\n") { it.resolve(resources) }

private fun UiText.resolve(resources: Resources): String = when (this) {
    is UiText.Resource -> resources.getString(id, *args.toTypedArray())
    is UiText.Raw -> text
}
