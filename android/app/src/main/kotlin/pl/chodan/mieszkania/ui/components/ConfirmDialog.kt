package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/**
 * Asks before an action; focus starts on the dismiss button. [danger] gives the confirm button the error colour.
 * While [inProgress] the confirm button shows a spinner and the dialog cannot be dismissed; the caller closes it when
 * the request ends.
 */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = stringResource(R.string.common_cancel),
    danger: Boolean = false,
    inProgress: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val extra = LocalExtraColors.current
    AlertDialog(
        onDismissRequest = { if (!inProgress) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !inProgress, dismissOnClickOutside = !inProgress),
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = { if (!inProgress) onConfirm() },
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (danger) colors.error else colors.primary,
                    contentColor = if (danger) colors.onError else colors.onPrimary,
                    disabledContainerColor = extra.disabledFill,
                    disabledContentColor = extra.disabledText,
                ),
            ) {
                if (inProgress) {
                    CircularProgressIndicator(
                        color = colors.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(16.dp),
                    )
                }
                Text(confirmLabel)
            }
        },
        dismissButton = {
            val focusRequester = remember { FocusRequester() }
            TextButton(
                onClick = onDismiss,
                enabled = !inProgress,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onPrimaryContainer),
                modifier = Modifier.focusRequester(focusRequester),
            ) {
                Text(dismissLabel)
            }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
        },
    )
}
