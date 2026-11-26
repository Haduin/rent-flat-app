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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.auth.AuthRepository

/**
 * The shell's tabs and month. Scoped to the `Shell` root entry, so it survives rotation and a new login starts fresh
 * on the Dashboard in the current month.
 */
@HiltViewModel
class ShellViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    clock: Clock,
) : ViewModel() {

    private val mutableTabs = MutableStateFlow(TabsState())
    val tabs: StateFlow<TabsState> = mutableTabs.asStateFlow()

    private val mutableMonth = MutableStateFlow(YearMonth.now(clock))
    val month: StateFlow<YearMonth> = mutableMonth.asStateFlow()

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

    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}

@Module
@InstallIn(SingletonComponent::class)
object ClockModule {

    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()
}
