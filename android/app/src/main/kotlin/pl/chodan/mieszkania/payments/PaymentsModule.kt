package pl.chodan.mieszkania.payments

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.ContractsApi
import pl.chodan.mieszkania.api.apis.PaymentsApi
import pl.chodan.mieszkania.api.models.SortOrder
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map
import pl.chodan.mieszkania.ui.format.toApiMonth

@Module
@InstallIn(SingletonComponent::class)
object PaymentsModule {

    // The same parameters as web: no sort field, descending.
    @Provides
    fun provideLoadPayments(api: PaymentsApi): LoadPayments = LoadPayments { month ->
        apiCall { api.getPaymentsForMonth(toApiMonth(month), sortField = null, sortOrder = SortOrder.DESC) }
            .map { it.toPaymentItems() }
    }

    @Provides
    fun provideGeneratePayments(api: ContractsApi): GeneratePayments = GeneratePayments { month ->
        apiCall { api.generateMonthlyPayments(toApiMonth(month)) }
    }

    @Provides
    fun provideLoadPaymentSplits(api: PaymentsApi): LoadPaymentSplits = LoadPaymentSplits { paymentId ->
        apiCall { api.getPaymentSplits(paymentId) }.map { it.toPaymentSplits() }
    }

    @Provides
    fun provideConfirmPayment(api: PaymentsApi): ConfirmPayment = ConfirmPayment { values ->
        apiCall { api.confirmPayment(values.toConfirmationDto()) }
    }

    @Provides
    fun provideSplitPayment(api: PaymentsApi): SplitPayment = SplitPayment { values ->
        apiCall { api.splitPayment(values.toSplitDto()) }
    }

    @Provides
    fun provideEditPayment(api: PaymentsApi): EditPayment = EditPayment { values ->
        apiCall { api.editPayment(values.toEditDto()) }
    }
}
