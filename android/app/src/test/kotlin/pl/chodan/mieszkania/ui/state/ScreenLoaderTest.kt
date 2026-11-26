package pl.chodan.mieszkania.ui.state

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenLoaderTest {

    @Test
    fun `a failed silent reload that cancelled a pull-to-refresh stops the refresh indicator`() = runTest {
        val refreshAnswer = CompletableDeferred<ApiResult<String>>()
        val answers = ArrayDeque(listOf(CompletableDeferred<ApiResult<String>>(ApiResult.Success("lista")), refreshAnswer))
        val loader = ScreenLoader(
            scope = this,
            onSessionExpired = {},
            fetch = { answers.removeFirstOrNull()?.await() ?: ApiResult.NetworkError },
        )
        loader.onVisible()
        advanceUntilIdle()

        loader.refresh()
        advanceUntilIdle()
        assertEquals(LoadState.Content("lista", isRefreshing = true), loader.state.value)

        loader.reloadSilently()
        advanceUntilIdle()

        assertEquals(LoadState.Content("lista"), loader.state.value)
        assertEquals(
            UserMessage(UiText.Resource(R.string.common_refresh_failed), UiText.Resource(R.string.network_error)),
            loader.messages.first(),
        )
    }

    @Test
    fun `a keyed loader loads a new key with the Loading state and the same key silently`() = runTest {
        val requested = mutableListOf<Int>()
        val gate = CompletableDeferred<Unit>()
        val loader = KeyedScreenLoader<Int, String>(scope = this, onSessionExpired = {}) { key ->
            requested += key
            if (1 < requested.size) gate.await()
            ApiResult.Success("umowa $key")
        }

        loader.onVisible(7)
        advanceUntilIdle()
        assertEquals(LoadState.Content("umowa 7"), loader.state.value)

        loader.onVisible(7)
        advanceUntilIdle()
        assertEquals(LoadState.Content("umowa 7"), loader.state.value)

        loader.onVisible(8)
        assertEquals(LoadState.Loading, loader.state.value)
        assertEquals(8, loader.key)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(LoadState.Content("umowa 8"), loader.state.value)
        assertEquals(listOf(7, 7, 8), requested)
    }

    @Test
    fun `an expired session expires it instead of showing a network error`() = runTest {
        var expired = 0
        val loader = ScreenLoader<String>(scope = this, onSessionExpired = { expired++ }) { ApiResult.SessionExpired }

        loader.onVisible()
        advanceUntilIdle()

        assertEquals(1, expired)
        assertEquals(LoadState.Loading, loader.state.value)
    }

    @Test
    fun `a failed first load shows the error kind of its failure`() = runTest {
        val answers = ArrayDeque<ApiResult<String>>(
            listOf(ApiResult.NetworkError, ApiResult.ServerError("X", "Brak dostępu", emptyList()), ApiResult.ServerError(null, null, emptyList())),
        )
        val loader = ScreenLoader(scope = this, onSessionExpired = {}) { answers.removeFirst() }

        loader.onVisible()
        advanceUntilIdle()
        assertEquals(LoadState.Error(LoadErrorKind.Network), loader.state.value)
        loader.retry()
        advanceUntilIdle()
        assertEquals(LoadState.Error(LoadErrorKind.Message("Brak dostępu")), loader.state.value)
        loader.retry()
        advanceUntilIdle()
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), loader.state.value)
    }

    @Test
    fun `a keyed loader ignores retry, refresh and reload before its first key`() = runTest {
        var loads = 0
        val loader = KeyedScreenLoader<Int, String>(scope = this, onSessionExpired = {}) { key ->
            loads++
            ApiResult.Success("umowa $key")
        }

        loader.retry()
        loader.refresh()
        loader.reloadSilently()
        advanceUntilIdle()

        assertEquals(0, loads)
        assertNull(loader.key)
        assertEquals(LoadState.Loading, loader.state.value)
    }
}
