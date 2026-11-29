package pl.chodan.model.notifications.routing

import io.github.smiley4.ktoropenapi.delete
import io.github.smiley4.ktoropenapi.post
import io.github.smiley4.ktoropenapi.route
import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.inject
import pl.chodan.context.actorSubject
import pl.chodan.error.ErrorCode
import pl.chodan.error.errors
import pl.chodan.model.notifications.dto.RegisterDeviceRequest
import pl.chodan.model.notifications.dto.UnregisterDeviceRequest
import pl.chodan.model.notifications.service.DeviceService

fun Application.configureDeviceRouting() {

    val deviceService by inject<DeviceService>()

    routing {
        authenticate("auth-jwt") {
            route("/devices", {
                tags = listOf("Devices")
            }) {
                post({
                    description = "Register the caller's device for push notifications"
                    operationId = "registerDevice"
                    errors(ErrorCode.VALIDATION_FAILED, ErrorCode.INVALID_PAYLOAD)
                    request { body<RegisterDeviceRequest>() }
                    response {
                        code(HttpStatusCode.NoContent) { description = "Registered" }
                    }
                }) {
                    val request = call.receive<RegisterDeviceRequest>()
                    deviceService.register(call.actorSubject(), request.token, request.platform)
                    call.respond(HttpStatusCode.NoContent)
                }
                delete({
                    description = "Unregister the caller's device from push notifications"
                    operationId = "unregisterDevice"
                    errors(ErrorCode.VALIDATION_FAILED, ErrorCode.INVALID_PAYLOAD)
                    request { body<UnregisterDeviceRequest>() }
                    response {
                        code(HttpStatusCode.NoContent) { description = "Unregistered" }
                    }
                }) {
                    deviceService.unregister(call.actorSubject(), call.receive<UnregisterDeviceRequest>().token)
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }
    }
}
