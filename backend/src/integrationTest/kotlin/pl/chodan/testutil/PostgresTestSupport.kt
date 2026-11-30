package pl.chodan.testutil

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.Schema
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.StdOutSqlLogger
import org.jetbrains.exposed.sql.addLogger
import org.jetbrains.exposed.sql.deleteAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.transactions.transaction
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import pl.chodan.database.DatabaseProviderContract
import pl.chodan.database.OperationalExpense
import pl.chodan.database.OperationalExpenseTemplate
import pl.chodan.database.Payment
import pl.chodan.database.PaymentSplit
import pl.chodan.database.Person
import pl.chodan.database.Room
import pl.chodan.model.apartment.database.Apartment
import pl.chodan.model.contract.database.Contract
import pl.chodan.model.contract.database.ContractHistory
import pl.chodan.model.notifications.database.PushDevice
import pl.chodan.model.notifications.service.DeviceService
import pl.chodan.model.notifications.service.NotificationDispatcher
import pl.chodan.model.notifications.service.PushSender

private class KPostgresContainer(image: String) : PostgreSQLContainer<KPostgresContainer>(DockerImageName.parse(image))

/**
 * One real Postgres container for the whole integration-test JVM (the "singleton container"
 * pattern), started lazily on first use and reused by every test class instead of paying the
 * ~seconds-long startup cost per class. Testcontainers' Ryuk sidecar removes it when the JVM
 * exits, so tests never need to call stop() themselves.
 */
object PostgresTestContainer {
    val instance: PostgreSQLContainer<*> by lazy {
        KPostgresContainer("postgres:16-alpine").apply { start() }
    }
}

// Same set DatabaseProvider creates in production, ordered parent-before-child for creation.
private val allTables = arrayOf(
    Apartment, Room, Person, Contract, ContractHistory, Payment, PaymentSplit, OperationalExpenseTemplate,
    OperationalExpense, PushDevice
)

/** Connects Exposed to the shared container and (re)creates the `flat` schema and tables. */
fun connectTestDatabase(): Database {
    val container = PostgresTestContainer.instance
    val database = Database.connect(
        url = container.jdbcUrl,
        driver = container.driverClassName,
        user = container.username,
        password = container.password
    )
    transaction(database) {
        val schema = Schema("flat")
        SchemaUtils.createSchema(schema)
        SchemaUtils.setSchema(schema)
        SchemaUtils.create(*allTables)
    }
    return database
}

/** Wipes every row so each test starts from a clean slate without restarting the container. */
fun Database.cleanTables() {
    transaction(this) {
        allTables.reversed().forEach { it.deleteAll() }
    }
}

/** Real [DatabaseProviderContract] backed by the Testcontainers-managed database, for Koin. */
class TestDatabaseProvider(private val database: Database) : DatabaseProviderContract {
    override suspend fun <T> dbQuery(block: suspend () -> T): T =
        newSuspendedTransaction(Dispatchers.IO, database) {
            addLogger(StdOutSqlLogger)
            block()
        }
}

/**
 * Global Koin wiring shared by every integration test: the services under test are plain
 * KoinComponents (constructed directly with `SomeService()`, mirroring how routing files use
 * them), so they resolve their dependencies from this global context rather than constructor
 * injection. Pushes go to a no-op sender unless [overrides] replaces it.
 */
fun startTestKoin(database: Database, overrides: Module? = null) {
    val defaults = module {
        single<DatabaseProviderContract> { TestDatabaseProvider(database) }
        single { DeviceService() }
        single<PushSender> { NoOpPushSender }
        single { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
        single { NotificationDispatcher(get(), get(), get()) }
    }
    startKoin { modules(listOfNotNull(defaults, overrides)) }
}

private object NoOpPushSender : PushSender {
    override suspend fun send(tokens: List<String>, data: Map<String, String>) = emptyList<String>()
}

/** Suspends until every notification published so far has been dispatched. */
suspend fun awaitNotifications() {
    GlobalContext.get().get<CoroutineScope>().coroutineContext.job.children.toList().joinAll()
}

fun stopTestKoin() {
    stopKoin()
}
