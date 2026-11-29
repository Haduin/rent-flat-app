package pl.chodan.mieszkania.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import java.time.YearMonth
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.push.NotificationPermissionStore
import pl.chodan.mieszkania.push.PendingDeepLinks
import pl.chodan.mieszkania.push.PushEnabled
import pl.chodan.mieszkania.push.PushRegistrar

private val SESSION_CHECK_RETRY = 5.seconds

/**
 * The shell's tabs and month. Scoped to the `Shell` root entry, so it survives rotation and a new login starts fresh
 * on the Dashboard in the current month.
 */
@HiltViewModel
class ShellViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val pushRegistrar: PushRegistrar,
    private val pendingDeepLinks: PendingDeepLinks,
    private val notificationPermissionStore: NotificationPermissionStore,
    @PushEnabled pushEnabled: Boolean,
    clock: Clock,
) : ViewModel() {

    private val mutableTabs = MutableStateFlow(TabsState())
    val tabs: StateFlow<TabsState> = mutableTabs.asStateFlow()

    private val mutableMonth = MutableStateFlow(YearMonth.now(clock))
    val month: StateFlow<YearMonth> = mutableMonth.asStateFlow()

    private val mutableAskNotificationPermission = MutableStateFlow(false)

    /** False until the stored flag has been read, and always without push. */
    val askNotificationPermission: StateFlow<Boolean> = mutableAskNotificationPermission.asStateFlow()

    init {
        if (pushEnabled) {
            viewModelScope.launch {
                mutableAskNotificationPermission.value = !notificationPermissionStore.wasAsked()
            }
        }
        viewModelScope.launch {
            pendingDeepLinks.paymentsMonth.filterNotNull().collectLatest { month ->
                showPayments(month)
                // Consumed only under a valid session: an expired one ends this shell, and the next login's applies it.
                if (isSessionValid()) pendingDeepLinks.consume()
            }
        }
    }

    fun selectTab(tab: Tab) = mutableTabs.update { it.selectTab(tab) }

    fun openMoreSection(section: ShellKey) = mutableTabs.update { it.openMoreSection(section) }

    fun push(key: ShellKey) = mutableTabs.update { it.push(key) }

    // Back on the Dashboard root is never routed here: no handler is enabled there, so the system exits the app.
    fun pop() = mutableTabs.update { it.pop() ?: it }

    fun previousMonth() = mutableMonth.update { it.minusMonths(1) }

    fun nextMonth() = mutableMonth.update { it.plusMonths(1) }

    fun setMonth(month: YearMonth) {
        mutableMonth.value = month
    }

    fun markNotificationPermissionAsked() {
        mutableAskNotificationPermission.value = false
        viewModelScope.launch { notificationPermissionStore.markAsked() }
    }

    private val mutableIsLoggingOut = MutableStateFlow(false)

    /** Never reset: the logout ends this shell. */
    val isLoggingOut: StateFlow<Boolean> = mutableIsLoggingOut.asStateFlow()

    fun logout() {
        mutableIsLoggingOut.value = true
        // A link left pending belongs to the session the user is ending.
        pendingDeepLinks.consume()
        viewModelScope.launch { pushRegistrar.unregisterThenLogout() }
    }

    private fun showPayments(month: YearMonth) {
        // Re-selecting the current tab would pop it to its root.
        if (Tab.Payments != tabs.value.selectedTab) selectTab(Tab.Payments)
        setMonth(month)
    }

    /** Asking for a token refreshes a stale one, which ends an expired session. Retries while it cannot tell (offline). */
    private suspend fun isSessionValid(): Boolean {
        while (true) {
            try {
                return null != authRepository.accessToken()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                delay(SESSION_CHECK_RETRY)
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object ClockModule {

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
