package pl.chodan.mieszkania.push

import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import pl.chodan.mieszkania.ApplicationScope
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.auth.SessionState
import pl.chodan.mieszkania.network.ApiResult

private const val TAG = "PushRegistrar"
private val LOGOUT_STEP_TIMEOUT = 3.seconds

/** Also bounds how long a logout waits for a registration already in flight. */
private val REGISTER_TIMEOUT = 5.seconds

fun interface RegisterDeviceToken {
    suspend operator fun invoke(token: String): ApiResult<Unit>
}

fun interface UnregisterDeviceToken {
    suspend operator fun invoke(token: String): ApiResult<Unit>
}

/** Keeps the backend's record of this device's FCM token in step with the session; every step is best effort. */
@Singleton
class PushRegistrar @Inject constructor(
    private val authRepository: AuthRepository,
    private val tokenSource: FcmTokenSource,
    private val registerDeviceToken: RegisterDeviceToken,
    private val unregisterDeviceToken: UnregisterDeviceToken,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    @param:PushEnabled private val pushEnabled: Boolean,
) {

    /** Held by registration and logout, so a registration cannot overtake the unregistration. */
    private val registrationMutex = Mutex()

    @Volatile
    private var loggingOut = false

    @Volatile
    private var registrationFailed = false

    /** Registers the token on every login for as long as the process lives. */
    fun start() {
        applicationScope.launch {
            // Latest, so a slow registration cannot hide a logout followed by a new login.
            authRepository.session.collectLatest { session ->
                if (SessionState.LoggedIn == session) registerCurrentToken()
            }
        }
    }

    /** Retries a registration that failed, for example because the device was offline at login. */
    fun onForeground() {
        if (pushEnabled && registrationFailed) {
            applicationScope.launch { registerCurrentToken() }
        }
    }

    fun onNewToken(token: String) {
        applicationScope.launch {
            // FCM may have started the process just for this call, with the stored session not read yet.
            authRepository.restoreSession()
            register(token)
        }
    }

    /** Non-cancellable, so a closed screen cannot leave the user logged in or the device registered. */
    suspend fun unregisterThenLogout() = withContext(NonCancellable) {
        // Set before waiting, so registrations queued ahead of this logout are skipped instead of delaying it.
        loggingOut = true
        registrationMutex.withLock {
            try {
                if (pushEnabled) unregisterDevice()
            } finally {
                try {
                    authRepository.logout()
                } finally {
                    loggingOut = false
                }
            }
        }
    }

    private suspend fun registerCurrentToken() {
        val token = fetchToken()
        if (null == token) registrationFailed = true else register(token)
    }

    private suspend fun register(token: String) = registrationMutex.withLock {
        if (loggingOut || SessionState.LoggedIn != authRepository.session.value) return@withLock
        when (val result = withTimeoutOrNull(REGISTER_TIMEOUT) { registerDeviceToken(token) }) {
            is ApiResult.Success -> registrationFailed = false
            // A background registrar must not end the user's session, so expiry is left to the screens.
            ApiResult.SessionExpired -> Log.i(TAG, "Device not registered, the session has expired")
            is ApiResult.Failure, null -> {
                registrationFailed = true
                Log.w(TAG, "Device not registered: ${result ?: "timed out"}")
            }
        }
    }

    private suspend fun unregisterDevice() {
        // Not withTimeout: its cancellation exception would escape and skip the token deletion.
        val result = withTimeoutOrNull(LOGOUT_STEP_TIMEOUT) { fetchToken()?.let { unregisterDeviceToken(it) } }
        when (result) {
            is ApiResult.Success -> Unit
            // The backend drops a deleted token once FCM reports it as unregistered.
            ApiResult.SessionExpired, is ApiResult.Failure, null -> deleteToken()
        }
    }

    private suspend fun fetchToken(): String? = try {
        tokenSource.token()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "FCM token unavailable", e)
        null
    }

    private suspend fun deleteToken() {
        withTimeoutOrNull(LOGOUT_STEP_TIMEOUT) {
            try {
                tokenSource.deleteToken()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "FCM token not deleted", e)
            }
        }
    }
}
