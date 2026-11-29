package pl.chodan.model.notifications.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory

class NotificationDispatcher(
    private val scope: CoroutineScope,
    private val deviceService: DeviceService,
    private val pushSender: PushSender,
) {
    private val logger = LoggerFactory.getLogger(NotificationDispatcher::class.java)

    /**
     * Pushes [event] to every device not owned by [actorSub]. Returns at once and never fails the caller.
     * Call it only after the change behind the event is committed, never inside `dbQuery`.
     */
    fun publish(event: NotificationEvent, actorSub: String) {
        scope.launch {
            try {
                val tokens = deviceService.tokensExcept(actorSub)
                if (tokens.isEmpty()) return@launch
                deviceService.removeTokens(pushSender.send(tokens, event.data))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.error(
                    "Nie udało się wysłać powiadomienia {} dla płatności {}", event.type, event.data["paymentId"], e
                )
            }
        }
    }
}
