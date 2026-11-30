package pl.chodan

import io.ktor.server.application.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.requestvalidation.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import pl.chodan.config.*
import pl.chodan.database.DatabaseProvider
import pl.chodan.database.DatabaseProviderContract
import pl.chodan.model.apartment.dto.apartmentValidation
import pl.chodan.model.apartment.routing.configureApartmentRouting
import pl.chodan.model.apartment.service.ApartmentService
import pl.chodan.error.configureErrorHandling
import pl.chodan.model.contract.dto.contractValidation
import pl.chodan.model.contract.routing.configureContractRouting
import pl.chodan.model.contract.service.ContractService
import pl.chodan.model.expenses.dto.expenseTemplateValidation
import pl.chodan.model.expenses.dto.expenseValidation
import pl.chodan.model.expenses.routing.configureExpenseRouting
import pl.chodan.model.expenses.routing.configureExpenseTemplateRouting
import pl.chodan.model.expenses.service.ExpenseService
import pl.chodan.model.expenses.service.ExpenseTemplateService
import pl.chodan.model.notifications.dto.notificationsValidation
import pl.chodan.model.notifications.routing.configureDeviceRouting
import pl.chodan.model.notifications.service.DeviceService
import pl.chodan.model.notifications.service.FcmPushSender
import pl.chodan.model.notifications.service.LoggingPushSender
import pl.chodan.model.notifications.service.NotificationDispatcher
import pl.chodan.model.notifications.service.PushSender
import pl.chodan.model.payments.dto.paymentValidation
import pl.chodan.model.payments.routing.configurePaymentRouting
import pl.chodan.model.payments.service.PaymentService
import pl.chodan.model.payments.service.launchLatePaymentsJob
import pl.chodan.model.persons.dto.personValidation
import pl.chodan.model.persons.routing.configurePersonRouting
import pl.chodan.model.persons.service.PersonService
import pl.chodan.model.room.routing.configureRoomRouting
import pl.chodan.model.room.service.RoomService
import pl.chodan.model.statistics.routing.configureStatisticsRouting
import pl.chodan.model.statistics.service.StatisticsService

fun main(args: Array<String>) = EngineMain.main(args)

fun RequestValidationConfig.allValidations() {
    contractValidation()
    expenseValidation()
    expenseTemplateValidation()
    paymentValidation()
    apartmentValidation()
    personValidation()
    notificationsValidation()
}

fun Application.module() {
    val config = createConfigFromYaml(environment)

    startKoin {
        modules(appModule(config))
    }

    configureModules()
    configureErrorHandling { allValidations() }
    configureOpenAPI()
    configureApartmentRouting()
    configurePersonRouting()
    configureRoomRouting()
    configureContractRouting()
    configurePaymentRouting()
    configureExpenseRouting()
    configureExpenseTemplateRouting()
    configureStatisticsRouting()
    configureDeviceRouting()
    launchLatePaymentsJob()
}

val appModule = { config: Config ->
    module {
        single<Config> { config }
        single<DatabaseProviderContract>(createdAtStart = true) { DatabaseProvider() }

        // Services
        singleOf(::ApartmentService)
        singleOf(::PersonService)
        singleOf(::RoomService)
        singleOf(::ContractService)
        singleOf(::PaymentService)
        singleOf(::ExpenseService)
        singleOf(::ExpenseTemplateService)
        singleOf(::StatisticsService)
        singleOf(::DeviceService)

        // Notifications
        single<PushSender> {
            val credentialsPath = config.notifications.fcmCredentialsPath
            if (credentialsPath.isBlank()) LoggingPushSender() else FcmPushSender(credentialsPath)
        }
        single { NotificationDispatcher(CoroutineScope(SupervisorJob() + Dispatchers.IO), get(), get()) }
    }
}

fun createConfigFromYaml(environment: ApplicationEnvironment): Config {
    return Config(
        ktor = KtorConfig(
            database = DatabaseConfig(
                url = environment.config.property("ktor.database.url").getString(),
                user = environment.config.property("ktor.database.user").getString(),
                password = environment.config.property("ktor.database.password").getString(),
                driver = environment.config.property("ktor.database.driver").getString(),
                maxPoolSize = environment.config.property("ktor.database.maxPoolSize").getString().toInt()
            ),
            cors = CorsConfig(
                allowedHosts = environment.config.property("ktor.cors.allowedHosts")
                    .getString()
                    .split(",")
                    .map { it.trim() }
            )
        ),
        keycloak = KeycloakConfig(
            url = environment.config.property("keycloak.url").getString(),
            clientId = environment.config.property("keycloak.clientId").getString(),
            realm = environment.config.property("keycloak.realm").getString(),
            tokenPath = environment.config.property("keycloak.tokenPath").getString()
        ),
        notifications = NotificationsConfig(
            fcmCredentialsPath = environment.config.property("notifications.fcm.credentialsPath").getString()
        )
    )
}
