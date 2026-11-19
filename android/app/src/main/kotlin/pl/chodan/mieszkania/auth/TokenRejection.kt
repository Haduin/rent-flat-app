package pl.chodan.mieszkania.auth

import io.ktor.http.HttpStatusCode

fun isInvalidGrant(status: Int, error: String?): Boolean =
    HttpStatusCode.BadRequest.value == status && "invalid_grant" == error

/** Only throttling and server errors can pass on a retry; any other rejected refresh ends the session. */
fun isTransientRefreshFailure(status: Int): Boolean =
    HttpStatusCode.TooManyRequests.value == status || HttpStatusCode.InternalServerError.value <= status
