package pl.chodan.mieszkania.apartments

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import pl.chodan.mieszkania.R

@Composable
fun LogoutConfirmDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.logout_dialog_title)) },
        text = { Text(stringResource(R.string.logout_dialog_text)) },
        confirmButton = {
            Button(onClick = onConfirm, shape = MaterialTheme.shapes.small) {
                Text(stringResource(R.string.logout_dialog_confirm))
            }
        },
        dismissButton = {
            val focusRequester = remember { FocusRequester() }
            TextButton(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                modifier = Modifier.focusRequester(focusRequester),
            ) {
                Text(stringResource(R.string.logout_dialog_dismiss))
            }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
        },
    )
}
