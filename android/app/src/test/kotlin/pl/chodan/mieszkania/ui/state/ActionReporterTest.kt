package pl.chodan.mieszkania.ui.state

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

class ActionReporterTest {

    private var expired = 0
    private var reloads = 0
    private val reporter = ActionReporter(onSessionExpired = { expired++ }, onSuccess = { reloads++ })

    @Test
    fun `a success sends its snackbar and reloads`() = runTest {
        reporter.report(ApiResult.Success(Unit), success = R.string.common_saved, failure = R.string.common_refresh_failed)

        assertEquals(UserMessage(UiText.Resource(R.string.common_saved)), reporter.messages.first())
        assertEquals(1, reloads)
        assertEquals(0, expired)
    }

    @Test
    fun `a failure sends the failure message without reloading`() = runTest {
        reporter.report(ApiResult.NetworkError, success = R.string.common_saved) { UserMessage(UiText.Raw("Nie udało się")) }

        assertEquals(UserMessage(UiText.Raw("Nie udało się")), reporter.messages.first())
        assertEquals(0, reloads)
    }

    @Test
    fun `an expired session only expires the session`() = runTest {
        reporter.report(ApiResult.SessionExpired, success = R.string.common_saved, failure = R.string.common_refresh_failed)

        assertEquals(1, expired)
        assertEquals(0, reloads)
        assertNull(withTimeoutOrNull(1) { reporter.messages.firstOrNull() })
    }
}
