package pl.chodan.mieszkania.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.LoginBanner
import pl.chodan.mieszkania.ui.components.LoginBannerVariant
import pl.chodan.mieszkania.ui.components.LogoTile
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

@Composable
fun LoginScreen(viewModel: LoginViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // safeDrawing includes the IME inset, so the form stays above the keyboard and the rest scrolls.
    BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(start = 24.dp, end = 24.dp, top = 40.dp, bottom = 28.dp),
        ) {
            Brand()
            Spacer(modifier = Modifier.height(32.dp))
            LoginForm(
                state = state,
                onUsernameChange = viewModel::onUsernameChange,
                onPasswordChange = viewModel::onPasswordChange,
                onSubmit = viewModel::onSubmit,
            )
        }
    }
}

@Composable
private fun Brand() {
    Column {
        LogoTile(size = 52.dp)
        Text(
            text = stringResource(R.string.login_title),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .padding(top = 22.dp, bottom = 8.dp)
                .semantics { heading() },
        )
        Text(
            text = stringResource(R.string.login_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 270.dp),
        )
    }
}

@Composable
private fun LoginForm(
    state: LoginUiState,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    var isPasswordVisible by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LoginTextField(
            value = state.username,
            onValueChange = onUsernameChange,
            label = stringResource(R.string.login_username_label),
            errorText = if (state.isUsernameMissing) stringResource(R.string.login_username_required) else null,
            readOnly = state.inProgress,
            contentType = ContentType.Username,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
            ),
        )
        LoginTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = stringResource(R.string.login_password_label),
            errorText = if (state.isPasswordMissing) stringResource(R.string.login_password_required) else null,
            readOnly = state.inProgress,
            contentType = ContentType.Password,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                    Icon(
                        painter = painterResource(if (isPasswordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        contentDescription = stringResource(
                            if (isPasswordVisible) R.string.login_hide_password else R.string.login_show_password,
                        ),
                        modifier = Modifier.size(22.dp),
                    )
                }
            },
        )
        Banner(state.banner)
        LoginButton(inProgress = state.inProgress, onClick = onSubmit)
    }
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    errorText: String?,
    readOnly: Boolean,
    contentType: ContentType,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = null != errorText,
        supportingText = errorText?.let { { Text(it) } },
        readOnly = readOnly,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        shape = MaterialTheme.shapes.small,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = colors.surface,
            unfocusedContainerColor = colors.surface,
            errorContainerColor = colors.surface,
            unfocusedBorderColor = LocalExtraColors.current.muted,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                this.contentType = contentType
                if (null != errorText) error(errorText)
            },
    )
}

@Composable
private fun Banner(banner: LoginBannerState) {
    when (banner) {
        LoginBannerState.None -> Unit
        LoginBannerState.InvalidCredentials -> LoginBanner(
            variant = LoginBannerVariant.Error,
            title = stringResource(R.string.login_invalid_credentials),
        )
        LoginBannerState.NetworkError -> LoginBanner(
            variant = LoginBannerVariant.Error,
            title = stringResource(R.string.network_error),
            secondLine = stringResource(R.string.network_error_hint),
        )
        LoginBannerState.Failed -> LoginBanner(
            variant = LoginBannerVariant.Error,
            title = stringResource(R.string.login_error_title),
        )
        LoginBannerState.SessionExpired -> LoginBanner(
            variant = LoginBannerVariant.SessionExpired,
            title = stringResource(R.string.login_session_expired),
        )
    }
}

@Composable
private fun LoginButton(inProgress: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val extraColors = LocalExtraColors.current
    Button(
        onClick = onClick,
        enabled = !inProgress,
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = extraColors.disabledFill,
            disabledContentColor = extraColors.disabledText,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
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
        Text(
            text = stringResource(if (inProgress) R.string.login_button_in_progress else R.string.login_button),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
