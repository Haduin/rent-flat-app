package pl.chodan.model.notifications.service

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import java.math.BigDecimal
import kotlin.test.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationDispatcherTest {

    private val deviceService = mockk<DeviceService>(relaxUnitFun = true)
    private val pushSender = mockk<PushSender>()
    private val event = PaymentConfirmed(
        paymentId = 7,
        tenantName = "Jan Kowalski",
        amount = BigDecimal("1500"),
        apartmentName = "Testowa 1",
        roomName = "Pokój 2",
        month = "2026-11"
    )

    private fun TestScope.publishAsActor() {
        NotificationDispatcher(backgroundScope, deviceService, pushSender).publish(event, "actor-sub")
        // advanceUntilIdle() ignores work that lives only in backgroundScope
        runCurrent()
    }

    @Test
    fun `publish sends the event data to every device except the actor's`() = runTest {
        coEvery { deviceService.tokensExcept("actor-sub") } returns listOf("token-a", "token-b")
        coEvery { pushSender.send(any(), any()) } returns emptyList()

        publishAsActor()

        coVerify(exactly = 1) {
            pushSender.send(
                listOf("token-a", "token-b"),
                mapOf(
                    "type" to "PAYMENT_CONFIRMED",
                    "paymentId" to "7",
                    "tenantName" to "Jan Kowalski",
                    "amount" to "1500.00",
                    "apartmentName" to "Testowa 1",
                    "roomName" to "Pokój 2",
                    "month" to "2026-11"
                )
            )
        }
    }

    @Test
    fun `publish removes the tokens the sender reports as invalid`() = runTest {
        coEvery { deviceService.tokensExcept("actor-sub") } returns listOf("token-a", "token-b")
        coEvery { pushSender.send(any(), any()) } returns listOf("token-b")

        publishAsActor()

        coVerify(exactly = 1) { deviceService.removeTokens(listOf("token-b")) }
    }

    @Test
    fun `publish swallows a failing sender`() = runTest {
        coEvery { deviceService.tokensExcept("actor-sub") } returns listOf("token-a")
        coEvery { pushSender.send(any(), any()) } throws IllegalStateException("FCM down")

        // an exception escaping backgroundScope would fail runTest
        publishAsActor()

        coVerify(exactly = 1) { pushSender.send(any(), any()) }
        coVerify(exactly = 0) { deviceService.removeTokens(any()) }
    }

    @Test
    fun `publish sends nothing when there are no recipients`() = runTest {
        coEvery { deviceService.tokensExcept("actor-sub") } returns emptyList()

        publishAsActor()

        coVerify(exactly = 1) { deviceService.tokensExcept("actor-sub") }
        coVerify(exactly = 0) { pushSender.send(any(), any()) }
    }
}
