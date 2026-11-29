package pl.chodan.model.notifications.routing

import io.ktor.server.application.*
import io.ktor.server.auth.*
import pl.chodan.context.KtorUserDetailsPrincipal
import pl.chodan.error.ApiException
import pl.chodan.error.ErrorCode

private class MissingActorException : ApiException(ErrorCode.UNAUTHORIZED, "Brak ważnego tokenu")

/** The JWT `sub` of the caller; usable only on routes under `authenticate`. */
fun ApplicationCall.actorSubject(): String =
    principal<KtorUserDetailsPrincipal>()?.userDetails?.subject ?: throw MissingActorException()
