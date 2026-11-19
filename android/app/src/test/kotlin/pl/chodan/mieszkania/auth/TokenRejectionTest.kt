package pl.chodan.mieszkania.auth

import org.junit.Assert.assertEquals
import org.junit.Test

class TokenRejectionTest {

    @Test
    fun `only 400 invalid_grant is an invalid grant`() {
        assertEquals(true, isInvalidGrant(status = 400, error = "invalid_grant"))
        assertEquals(false, isInvalidGrant(status = 400, error = "invalid_client"))
        assertEquals(false, isInvalidGrant(status = 502, error = "invalid_grant"))
    }

    @Test
    fun `server errors and throttling are transient refresh failures`() {
        listOf(500, 502, 503, 429).forEach { status ->
            assertEquals("status $status", true, isTransientRefreshFailure(status))
        }
    }

    @Test
    fun `any other 4xx refresh rejection ends the session`() {
        listOf(400, 401, 403).forEach { status ->
            assertEquals("status $status", false, isTransientRefreshFailure(status))
        }
    }
}
