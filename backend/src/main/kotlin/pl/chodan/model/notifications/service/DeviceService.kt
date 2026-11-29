package pl.chodan.model.notifications.service

import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.SqlExpressionBuilder.neq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.javatime.CurrentDateTime
import org.jetbrains.exposed.sql.upsert
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.postgresql.util.PSQLException
import pl.chodan.database.DatabaseProviderContract
import pl.chodan.model.notifications.database.PushDevice
import pl.chodan.model.notifications.dto.DevicePlatform
import java.sql.SQLException

class DeviceService : KoinComponent {

    private val databaseProvider by inject<DatabaseProviderContract>()

    /** A token identifies one app installation, so registering a known one moves it to [subject]. */
    suspend fun register(subject: String, token: String, platform: DevicePlatform): Unit = deviceQuery {
        PushDevice.upsert(PushDevice.token, onUpdateExclude = listOf(PushDevice.createdAt)) {
            it[userSubject] = subject
            it[PushDevice.token] = token
            it[PushDevice.platform] = platform
            it[updatedAt] = CurrentDateTime
        }
    }

    suspend fun unregister(subject: String, token: String): Unit = deviceQuery {
        PushDevice.deleteWhere { (PushDevice.token eq token) and (userSubject eq subject) }
    }

    suspend fun tokensExcept(subject: String): List<String> = deviceQuery {
        PushDevice.select(PushDevice.token)
            .where { PushDevice.userSubject neq subject }
            .map { it[PushDevice.token] }
    }

    suspend fun removeTokens(tokens: List<String>) {
        if (tokens.isEmpty()) return
        deviceQuery {
            PushDevice.deleteWhere { token inList tokens }
        }
    }

    /**
     * PostgreSQL error messages can quote row values, device tokens included. The error is replaced inside the
     * transaction, before Exposed logs it, and keeps only what is safe to log: the SQL state, the original
     * error's class name and the violated constraint's name. It stays an [SQLException], so Exposed still
     * retries and reports it.
     */
    private suspend fun <T> deviceQuery(block: () -> T): T = databaseProvider.dbQuery {
        try {
            block()
        } catch (e: SQLException) {
            val original = e.cause ?: e
            val constraint = (original as? PSQLException)?.serverErrorMessage?.constraint
            val message = listOfNotNull(
                "Błąd bazy danych urządzeń, SQLState ${e.sqlState}",
                original.javaClass.name,
                constraint?.let { "constraint $it" },
            ).joinToString()
            // No cause on purpose: it would carry the original message into the log.
            throw SQLException(message, e.sqlState).apply { stackTrace = e.stackTrace }
        }
    }
}
