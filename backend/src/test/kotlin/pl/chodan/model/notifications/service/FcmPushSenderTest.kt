package pl.chodan.model.notifications.service

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.ErrorCode
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.BatchResponse
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingException
import com.google.firebase.messaging.MessagingErrorCode
import com.google.firebase.messaging.MulticastMessage
import com.google.firebase.messaging.SendResponse
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FcmPushSenderTest {

    private val data = mapOf("type" to "PAYMENT_CONFIRMED")

    @AfterTest
    fun tearDown() {
        unmockkAll()
    }

    @Test
    fun `missing credentials file fails on send, not on construction`() = runTest {
        val sender = FcmPushSender("build/no-such-dir/firebase-credentials.json")

        assertFailsWith<IOException> { sender.send(listOf("token-a"), data) }
    }

    @Test
    fun `unreadable credentials fail without quoting the file`() = runTest {
        mockkStatic(GoogleCredentials::class)
        every { GoogleCredentials.fromStream(any()) } throws IOException("Unrecognized token 'secret-key'")

        val failure = assertFailsWith<IOException> {
            FcmPushSender(credentialsFile()).send(listOf("token-a"), data)
        }

        assertTrue("java.io.IOException" in failure.message.orEmpty())
        assertFalse("secret-key" in failure.stackTraceToString())
        assertNull(failure.cause)
    }

    @Test
    fun `send splits tokens into chunks of 500 and reports the unregistered ones`() = runTest {
        val messaging = messagingReturning(
            batch(listOf(failed(MessagingErrorCode.UNREGISTERED), failed(MessagingErrorCode.UNAVAILABLE)) + List(498) { delivered() }),
            batch(listOf(failed(MessagingErrorCode.UNREGISTERED))),
        )

        val invalid = FcmPushSender(credentialsFile()).send(List(501) { "token-$it" }, data)

        assertEquals(listOf("token-0", "token-500"), invalid)
        verify(exactly = 2) { messaging.sendEachForMulticast(any<MulticastMessage>()) }
    }

    @Test
    fun `invalid argument is reported when another token in the batch was delivered`() = runTest {
        messagingReturning(batch(listOf(failed(MessagingErrorCode.INVALID_ARGUMENT), delivered())))

        val invalid = FcmPushSender(credentialsFile()).send(listOf("token-a", "token-b"), data)

        assertEquals(listOf("token-a"), invalid)
    }

    @Test
    fun `invalid argument is not reported when nothing in the batch was delivered`() = runTest {
        messagingReturning(
            batch(listOf(failed(MessagingErrorCode.INVALID_ARGUMENT), failed(MessagingErrorCode.UNREGISTERED))),
        )

        val invalid = FcmPushSender(credentialsFile()).send(listOf("token-a", "token-b"), data)

        assertEquals(listOf("token-b"), invalid)
    }

    @Test
    fun `send logs the error code and cause without tokens or the service account address`() = runTest {
        val cause = IOException("invalid_grant for token-a, iss: push@project.iam.gserviceaccount.com")
        messagingReturning(batch(listOf(failed(code = null, message = "Request failed", cause = cause))))
        val logger = LoggerFactory.getLogger(FcmPushSender::class.java) as Logger
        val appender = ListAppender<ILoggingEvent>().apply { start() }
        logger.addAppender(appender)

        try {
            FcmPushSender(credentialsFile()).send(listOf("token-a"), data)
        } finally {
            logger.detachAppender(appender)
        }

        val log = appender.list.single().formattedMessage
        assertTrue("UNKNOWN" in log, log)
        assertTrue("Request failed" in log, log)
        assertTrue("invalid_grant for <token>, iss: <email>" in log, log)
        assertFalse("token-a" in log, log)
        assertFalse("gserviceaccount" in log, log)
    }

    private fun credentialsFile() = File.createTempFile("fake-credentials", ".json").apply { deleteOnExit() }.path

    private fun messagingReturning(vararg batches: BatchResponse): FirebaseMessaging {
        val messaging = mockk<FirebaseMessaging>()
        mockkStatic(GoogleCredentials::class, FirebaseApp::class, FirebaseMessaging::class)
        every { GoogleCredentials.fromStream(any()) } returns mockk(relaxed = true)
        every { FirebaseApp.initializeApp(any<FirebaseOptions>()) } returns mockk()
        every { FirebaseMessaging.getInstance(any()) } returns messaging
        every { messaging.sendEachForMulticast(any<MulticastMessage>()) } returnsMany batches.toList()
        return messaging
    }

    private fun batch(results: List<SendResponse>) = mockk<BatchResponse> { every { responses } returns results }

    private fun delivered() = mockk<SendResponse> { every { isSuccessful } returns true }

    private fun failed(code: MessagingErrorCode?, message: String = "rejected", cause: Throwable? = null): SendResponse {
        val failure = mockk<FirebaseMessagingException>()
        every { failure.messagingErrorCode } returns code
        every { failure.errorCode } returns ErrorCode.UNKNOWN
        every { failure.message } returns message
        every { failure.cause } returns cause
        return mockk {
            every { isSuccessful } returns false
            every { exception } returns failure
        }
    }
}
