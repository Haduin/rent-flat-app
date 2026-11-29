package pl.chodan.model.notifications.service

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.AndroidConfig
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingException
import com.google.firebase.messaging.MessagingErrorCode
import com.google.firebase.messaging.MulticastMessage
import org.slf4j.LoggerFactory
import java.io.FileInputStream
import java.io.IOException

private const val MAX_TOKENS_PER_MULTICAST = 500
private const val MAX_LOGGED_CAUSES = 5
private val EMAIL = Regex("""[\w.+-]+@[\w.-]+""")

class FcmPushSender(private val credentialsPath: String) : PushSender {

    private val logger = LoggerFactory.getLogger(FcmPushSender::class.java)

    // Initialised on the first send, so bad credentials fail the push and never whoever resolves the sender.
    private val messaging: FirebaseMessaging by lazy {
        val options = FirebaseOptions.builder().setCredentials(readCredentials()).build()
        FirebaseMessaging.getInstance(FirebaseApp.initializeApp(options))
    }

    private fun readCredentials(): GoogleCredentials {
        // Outside the try: a failure to open the file names only its path.
        val stream = FileInputStream(credentialsPath)
        return try {
            stream.use { GoogleCredentials.fromStream(it) }
        } catch (e: Exception) {
            // A parser message can quote the file, so only the exception type is passed on.
            throw IOException("Nie można odczytać poświadczeń FCM: ${e.javaClass.name}")
        }
    }

    override suspend fun send(tokens: List<String>, data: Map<String, String>): List<String> =
        tokens.chunked(MAX_TOKENS_PER_MULTICAST).flatMap { chunk -> sendChunk(chunk, data) }

    // addAllTokens is deprecated in favour of Firebase installation IDs, but the clients register FCM tokens.
    @Suppress("DEPRECATION")
    private fun sendChunk(tokens: List<String>, data: Map<String, String>): List<String> {
        val message = MulticastMessage.builder()
            .addAllTokens(tokens)
            .putAllData(data)
            .setAndroidConfig(AndroidConfig.builder().setPriority(AndroidConfig.Priority.HIGH).build())
            .build()
        val responses = messaging.sendEachForMulticast(message).responses
        val failures = tokens.zip(responses)
            .filterNot { (_, response) -> response.isSuccessful }
            .map { (token, response) -> token to response.exception }
        if (failures.isNotEmpty()) logFailures(tokens, failures.map { (_, exception) -> exception })
        // INVALID_ARGUMENT also means a malformed message: only a delivery in the same batch rules that out.
        val anyDelivered = failures.size < responses.size
        return failures
            .filter { (_, exception) ->
                val code = exception.messagingErrorCode
                MessagingErrorCode.UNREGISTERED == code ||
                    (MessagingErrorCode.INVALID_ARGUMENT == code && anyDelivered)
            }
            .map { (token, _) -> token }
    }

    private fun logFailures(tokens: List<String>, exceptions: List<FirebaseMessagingException>) {
        val first = exceptions.first()
        logger.warn(
            "FCM odrzuciło {} z {} wiadomości, kody błędów: {}; pierwszy błąd ({}): {}",
            exceptions.size,
            tokens.size,
            exceptions.map { it.messagingErrorCode }.distinct(),
            first.errorCode,
            describe(first, tokens)
        )
    }

    /** The cause chain as text, without device tokens or the service account address. */
    private fun describe(exception: Throwable, tokens: List<String>): String {
        val chain = generateSequence(exception) { it.cause }
            .take(MAX_LOGGED_CAUSES)
            .joinToString(" <- ") { "${it.javaClass.name}: ${it.message}" }
        return tokens.fold(chain) { text, token -> text.replace(token, "<token>") }.replace(EMAIL, "<email>")
    }
}
