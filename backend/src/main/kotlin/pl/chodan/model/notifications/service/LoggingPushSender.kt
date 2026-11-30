package pl.chodan.model.notifications.service

import org.slf4j.LoggerFactory

/** Used when no FCM credentials are configured: nothing leaves the backend. */
class LoggingPushSender : PushSender {

    private val logger = LoggerFactory.getLogger(LoggingPushSender::class.java)

    override suspend fun send(tokens: List<String>, data: Map<String, String>): List<String> {
        logger.info("FCM nieskonfigurowane: pominięto push {} do {} urządzeń", data["type"], tokens.size)
        return emptyList()
    }
}
