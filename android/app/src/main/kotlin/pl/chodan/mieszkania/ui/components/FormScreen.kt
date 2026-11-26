package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.state.UserMessage
import pl.chodan.mieszkania.ui.state.asString
import pl.chodan.mieszkania.ui.theme.CONTENT_MAX_WIDTH
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/**
 * A full-screen form: close icon and title on top, the scrollable [content] fields (with [formError] as a banner above
 * them), and a sticky "Anuluj" / submit bar that rides above the keyboard. Back and close do nothing while [inProgress].
 */
@Composable
fun FormScreen(
    title: String,
    submitLabel: String,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
    danger: Boolean = false,
    inProgress: Boolean = false,
    submitEnabled: Boolean = true,
    formError: UserMessage? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dismissUnlessBusy = { if (!inProgress) onDismiss() }
    Dialog(
        onDismissRequest = dismissUnlessBusy,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                FormTopBar(title = title, closeEnabled = !inProgress, onClose = dismissUnlessBusy)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .widthIn(max = CONTENT_MAX_WIDTH)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 18.dp),
                    ) {
                        if (null != formError) {
                            LoginBanner(
                                variant = LoginBannerVariant.Error,
                                title = formError.summary.asString(),
                                secondLine = formError.detail?.asString(),
                            )
                        }
                        content()
                    }
                }
                FormBottomBar(
                    submitLabel = submitLabel,
                    danger = danger,
                    inProgress = inProgress,
                    submitEnabled = submitEnabled,
                    onSubmit = onSubmit,
                    onCancel = dismissUnlessBusy,
                )
            }
        }
    }
}

@Composable
private fun FormTopBar(title: String, closeEnabled: Boolean, onClose: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .widthIn(max = CONTENT_MAX_WIDTH)
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(start = 4.dp, end = 14.dp),
        ) {
            IconButton(onClick = onClose, enabled = closeEnabled) {
                Icon(
                    painter = painterResource(R.drawable.ic_x),
                    contentDescription = stringResource(R.string.common_close),
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 23.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .semantics { heading() },
            )
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun FormBottomBar(
    submitLabel: String,
    danger: Boolean,
    inProgress: Boolean,
    submitEnabled: Boolean,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val extra = LocalExtraColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.imePadding().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .widthIn(max = CONTENT_MAX_WIDTH)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            OutlinedButton(
                onClick = onCancel,
                enabled = !inProgress,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, colors.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.onSurface),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text(text = stringResource(R.string.common_cancel), style = MaterialTheme.typography.labelLarge)
            }
            Button(
                onClick = onSubmit,
                enabled = submitEnabled && !inProgress,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (danger) colors.error else colors.primary,
                    contentColor = if (danger) colors.onError else colors.onPrimary,
                    disabledContainerColor = extra.disabledFill,
                    disabledContentColor = extra.disabledText,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                if (inProgress) {
                    CircularProgressIndicator(
                        color = colors.primary,
                        trackColor = colors.outline,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                }
                Text(text = submitLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}
