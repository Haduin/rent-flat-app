package pl.chodan.model.notifications.service

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.classic.spi.ThrowableProxyUtil
import ch.qos.logback.core.read.ListAppender
import kotlinx.coroutines.runBlocking
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import pl.chodan.model.notifications.database.PushDevice
import pl.chodan.model.notifications.dto.DevicePlatform
import pl.chodan.testutil.cleanTables
import pl.chodan.testutil.connectTestDatabase
import pl.chodan.testutil.startTestKoin
import pl.chodan.testutil.stopTestKoin
import java.sql.SQLException

class DeviceServiceIntegrationTest {

    private val database = connectTestDatabase()

    @BeforeEach
    fun setUp() {
        database.cleanTables()
        startTestKoin(database)
    }

    @AfterEach
    fun tearDown() {
        stopTestKoin()
    }

    private fun storedDevices() = transaction(database) { PushDevice.selectAll().toList() }

    private fun storedTokens() = storedDevices().map { it[PushDevice.token] }.toSet()

    @Test
    fun `register reassigns a known token to the new subject and keeps one row and created_at`() = runBlocking {
        val service = DeviceService()
        service.register("anna", "token-1", DevicePlatform.ANDROID)
        val original = storedDevices().single()

        service.register("jan", "token-1", DevicePlatform.ANDROID)

        val reassigned = storedDevices().single()
        assertEquals("jan", reassigned[PushDevice.userSubject])
        assertEquals(original[PushDevice.createdAt], reassigned[PushDevice.createdAt])
        assertTrue(reassigned[PushDevice.updatedAt].isAfter(original[PushDevice.updatedAt]))
    }

    @Test
    fun `register stores a poorly compressible token of the maximum accepted length`() = runBlocking {
        // The unique index rejects entries above about 2700 bytes, which a repetitive token would never reach.
        val token = List(2048) { (('a'..'z') + ('A'..'Z') + ('0'..'9')).random() }.joinToString("")

        DeviceService().register("anna", token, DevicePlatform.ANDROID)

        assertEquals(setOf(token), storedTokens())
    }

    @Test
    fun `tokensExcept omits the subject's tokens and removeTokens deletes only the listed ones`() = runBlocking {
        val service = DeviceService()
        service.register("anna", "anna-phone", DevicePlatform.ANDROID)
        service.register("jan", "jan-phone", DevicePlatform.ANDROID)
        service.register("jan", "jan-tablet", DevicePlatform.ANDROID)

        assertEquals(setOf("jan-phone", "jan-tablet"), service.tokensExcept("anna").toSet())

        service.removeTokens(emptyList())
        assertEquals(setOf("anna-phone", "jan-phone", "jan-tablet"), storedTokens())

        service.removeTokens(listOf("jan-phone", "unknown"))
        assertEquals(setOf("anna-phone", "jan-tablet"), storedTokens())
    }

    @Test
    fun `unregister removes only a row matching both token and subject`() = runBlocking {
        val service = DeviceService()
        service.register("anna", "anna-phone", DevicePlatform.ANDROID)
        service.register("anna", "anna-tablet", DevicePlatform.ANDROID)

        service.unregister("jan", "anna-phone")
        service.unregister("anna", "unknown")
        assertEquals(setOf("anna-phone", "anna-tablet"), storedTokens())

        service.unregister("anna", "anna-phone")
        assertEquals(setOf("anna-tablet"), storedTokens())
    }

    @Test
    fun `a database error exposes the SQL state but never the device token`() {
        val service = DeviceService()
        val token = "secret-device-token"
        runBlocking { service.register("anna", "$token-stored", DevicePlatform.ANDROID) }
        // Both failures make PostgreSQL quote the token in its error message.
        executeSql(
            "ALTER TABLE flat.push_device ADD CONSTRAINT reject_token CHECK (token <> '$token')",
            """CREATE FUNCTION flat.reject_delete() RETURNS trigger LANGUAGE plpgsql
               AS 'BEGIN RAISE EXCEPTION ''cannot delete %'', OLD.token; END'""",
            "CREATE TRIGGER reject_delete BEFORE DELETE ON flat.push_device " +
                "FOR EACH ROW EXECUTE FUNCTION flat.reject_delete()",
        )
        val logs = ListAppender<ILoggingEvent>().apply { start() }
        val rootLogger = LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME) as Logger
        rootLogger.addAppender(logs)
        // Production logs Exposed from INFO; the test classpath resolves a logback.xml that would hide its warnings.
        val exposedLogger = LoggerFactory.getLogger("Exposed") as Logger
        val exposedLevel = exposedLogger.level
        exposedLogger.level = Level.INFO
        try {
            val failures = listOf<suspend () -> Unit>(
                { service.register("anna", token, DevicePlatform.ANDROID) },
                { service.removeTokens(listOf("$token-stored")) },
                { service.unregister("anna", "$token-stored") },
            ).map { call -> assertThrows(SQLException::class.java) { runBlocking { call() } } }

            val logged = logs.list.joinToString { event ->
                event.formattedMessage + event.throwableProxy?.let { ThrowableProxyUtil.asString(it) }.orEmpty()
            }
            val output = logged + failures.joinToString { it.stackTraceToString() }
            assertFalse(output.contains(token), output)
            assertEquals(listOf("23514", "P0001", "P0001"), failures.map { it.sqlState })
            assertTrue(logged.contains("23514"), logged)
            assertTrue(logged.contains("org.postgresql.util.PSQLException"), logged)
            assertTrue(logged.contains("constraint reject_token"), logged)
        } finally {
            rootLogger.detachAppender(logs)
            exposedLogger.level = exposedLevel
            executeSql(
                "DROP TRIGGER reject_delete ON flat.push_device",
                "DROP FUNCTION flat.reject_delete()",
                "ALTER TABLE flat.push_device DROP CONSTRAINT reject_token",
            )
        }
    }

    private fun executeSql(vararg statements: String) {
        transaction(database) { statements.forEach { exec(it) } }
    }
}
