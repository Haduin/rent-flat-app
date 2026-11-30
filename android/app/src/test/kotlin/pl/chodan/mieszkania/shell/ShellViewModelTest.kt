package pl.chodan.mieszkania.shell

import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.push.FcmTokenSource
import pl.chodan.mieszkania.push.NotificationPermissionStore
import pl.chodan.mieszkania.push.PendingDeepLinks
import pl.chodan.mieszkania.push.PushRegistrar

class ShellViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-19T10:00:00Z"), ZoneOffset.UTC)
    private val pendingDeepLinks = PendingDeepLinks()
    private val unregistered = mutableListOf<String>()

    private val permissionStore = object : NotificationPermissionStore {
        var asked = false

        override suspend fun wasAsked(): Boolean = asked

        override suspend fun markAsked() {
            asked = true
        }
    }

    private val pushRegistrar = PushRegistrar(
        authRepository = authRepository,
        tokenSource = object : FcmTokenSource {
            override suspend fun token(): String = "fcm-token"

            override suspend fun deleteToken() = Unit
        },
        registerDeviceToken = { ApiResult.Success(Unit) },
        unregisterDeviceToken = { token ->
            unregistered += token
            ApiResult.Success(Unit)
        },
        applicationScope = CoroutineScope(Dispatchers.Unconfined),
        pushEnabled = true,
    )

    private fun viewModel(pushEnabled: Boolean = true) = ShellViewModel(
        authRepository = authRepository,
        pushRegistrar = pushRegistrar,
        pendingDeepLinks = pendingDeepLinks,
        notificationPermissionStore = permissionStore,
        pushEnabled = pushEnabled,
        clock = clock,
    )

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
    fun `a pending link opens the payments of its month and is consumed once`() = runTest {
        pendingDeepLinks.openPayments(YearMonth.of(2026, 9))

        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(Tab.Payments, viewModel.tabs.value.selectedTab)
        assertEquals(YearMonth.of(2026, 9), viewModel.month.value)
        assertNull(pendingDeepLinks.paymentsMonth.value)
    }

    @Test
    fun `a link arriving on the payments tab sets the month without re-selecting the tab`() = runTest {
        val viewModel = viewModel()
        viewModel.selectTab(Tab.Payments)
        // Re-selecting the tab would pop this entry.
        viewModel.push(ApartmentDetail(4))
        advanceUntilIdle()

        pendingDeepLinks.openPayments(YearMonth.of(2026, 9))
        advanceUntilIdle()

        assertEquals(ApartmentDetail(4), viewModel.tabs.value.visibleKey)
        assertEquals(YearMonth.of(2026, 9), viewModel.month.value)
    }

    @Test
    fun `a link met by an expired session stays pending and is applied after the next login`() = runTest {
        authRepository.accessTokenResult = null
        pendingDeepLinks.openPayments(YearMonth.of(2026, 9))
        viewModel()
        advanceUntilIdle()
        assertEquals(YearMonth.of(2026, 9), pendingDeepLinks.paymentsMonth.value)

        authRepository.accessTokenResult = "access-token"
        val nextShell = viewModel()
        advanceUntilIdle()

        assertEquals(Tab.Payments, nextShell.tabs.value.selectedTab)
        assertEquals(YearMonth.of(2026, 9), nextShell.month.value)
        assertNull(pendingDeepLinks.paymentsMonth.value)
    }

    @Test
    fun `while the session cannot be checked the link stays pending, until a check succeeds`() = runTest {
        authRepository.accessTokenFailure = IOException("offline")
        pendingDeepLinks.openPayments(YearMonth.of(2026, 9))
        val viewModel = viewModel()
        runCurrent()
        assertEquals(Tab.Payments, viewModel.tabs.value.selectedTab)
        assertEquals(YearMonth.of(2026, 9), pendingDeepLinks.paymentsMonth.value)

        authRepository.accessTokenFailure = null
        advanceTimeBy(6_000)

        assertNull(pendingDeepLinks.paymentsMonth.value)
    }

    @Test
    fun `a deliberate logout drops a link that is still pending`() = runTest {
        authRepository.accessTokenResult = null
        pendingDeepLinks.openPayments(YearMonth.of(2026, 9))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.logout()
        advanceUntilIdle()

        assertNull(pendingDeepLinks.paymentsMonth.value)
    }

    @Test
    fun `logout unregisters the device before logging out`() = runTest {
        val viewModel = viewModel()

        viewModel.logout()
        assertTrue(viewModel.isLoggingOut.value)
        advanceUntilIdle()

        assertEquals(listOf("fcm-token"), unregistered)
        assertEquals(1, authRepository.logoutCalls)
    }

    @Test
    fun `the notification permission is asked for only until it is marked as asked`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertTrue(viewModel.askNotificationPermission.value)

        viewModel.markNotificationPermissionAsked()
        advanceUntilIdle()

        assertFalse(viewModel.askNotificationPermission.value)
        val nextShell = viewModel()
        advanceUntilIdle()
        assertFalse(nextShell.askNotificationPermission.value)
    }

    @Test
    fun `without push the notification permission is neither asked for nor marked`() = runTest {
        val viewModel = viewModel(pushEnabled = false)
        advanceUntilIdle()

        assertFalse(viewModel.askNotificationPermission.value)
        assertFalse(permissionStore.asked)
    }
}
