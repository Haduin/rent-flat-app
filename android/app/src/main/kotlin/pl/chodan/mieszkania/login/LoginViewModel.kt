package pl.chodan.mieszkania.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.auth.LoginOutcome
import pl.chodan.mieszkania.auth.SessionState

enum class LoginBannerState { None, InvalidCredentials, NetworkError, Failed, SessionExpired }

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val isUsernameMissing: Boolean = false,
    val isPasswordMissing: Boolean = false,
    val inProgress: Boolean = false,
    val banner: LoginBannerState = LoginBannerState.None,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    // A Login entry is created only after the session has become LoggedOut, and expireSession() is a no-op from
    // there, so reading the session once is enough to derive the expired banner.
    private val mutableState = MutableStateFlow(
        LoginUiState(
            banner = if (SessionState.LoggedOut(expired = true) == authRepository.session.value) {
                LoginBannerState.SessionExpired
            } else {
                LoginBannerState.None
            },
        ),
    )
    val state: StateFlow<LoginUiState> = mutableState.asStateFlow()

    fun onUsernameChange(username: String) {
        mutableState.update { it.copy(username = username, isUsernameMissing = false) }
    }

    fun onPasswordChange(password: String) {
        mutableState.update { it.copy(password = password, isPasswordMissing = false) }
    }

    fun onSubmit() {
        val current = mutableState.value
        if (current.inProgress) return
        val isUsernameMissing = current.username.isBlank()
        val isPasswordMissing = current.password.isBlank()
        val canSubmit = !isUsernameMissing && !isPasswordMissing
        mutableState.value = current.copy(
            isUsernameMissing = isUsernameMissing,
            isPasswordMissing = isPasswordMissing,
            inProgress = canSubmit,
            banner = LoginBannerState.None,
        )
        if (!canSubmit) return
        viewModelScope.launch {
            // On success the session change replaces this screen, so the progress state is kept until then.
            val banner = when (authRepository.login(current.username.trim(), current.password)) {
                LoginOutcome.Success -> {
                    mutableState.update { it.copy(password = "") }
                    return@launch
                }
                LoginOutcome.InvalidCredentials -> LoginBannerState.InvalidCredentials
                LoginOutcome.NetworkError -> LoginBannerState.NetworkError
                LoginOutcome.Failed -> LoginBannerState.Failed
            }
            mutableState.update { it.copy(inProgress = false, banner = banner) }
        }
    }
}
