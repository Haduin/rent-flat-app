package pl.chodan.mieszkania.shell

import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.auth.FakeAuthRepository

class ShellViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-19T10:00:00Z"), ZoneOffset.UTC)

    private fun viewModel() = ShellViewModel(authRepository = authRepository, clock = clock)

    @Test
    fun `a new shell starts on the dashboard in the current month`() {
        val viewModel = viewModel()

        assertEquals(TabsState(), viewModel.tabs.value)
        assertEquals(YearMonth.of(2026, 11), viewModel.month.value)
    }

    @Test
    fun `the month steps back and forward and can be set`() {
        val viewModel = viewModel()

        viewModel.previousMonth()
        assertEquals(YearMonth.of(2026, 10), viewModel.month.value)

        viewModel.nextMonth()
        viewModel.nextMonth()
        assertEquals(YearMonth.of(2026, 12), viewModel.month.value)

        viewModel.setMonth(YearMonth.of(2025, 1))
        assertEquals(YearMonth.of(2025, 1), viewModel.month.value)
    }

    @Test
    fun `navigation goes through the tabs reducer`() {
        val viewModel = viewModel()

        viewModel.push(ApartmentDetail(4))
        viewModel.openMoreSection(TemplatesRoot)
        assertEquals(TabsState().push(ApartmentDetail(4)).openMoreSection(TemplatesRoot), viewModel.tabs.value)

        viewModel.pop()
        assertEquals(Tab.Dashboard, viewModel.tabs.value.selectedTab)

        viewModel.selectTab(Tab.Expenses)
        assertEquals(ExpensesRoot, viewModel.tabs.value.visibleKey)
    }

    @Test
    fun `pop on the dashboard root leaves the state unchanged`() {
        val viewModel = viewModel()

        viewModel.pop()

        assertEquals(TabsState(), viewModel.tabs.value)
    }

    @Test
    fun `logout logs out of the auth repository`() = runTest {
        val viewModel = viewModel()

        viewModel.logout()
        advanceUntilIdle()

        assertEquals(1, authRepository.logoutCalls)
    }
}
