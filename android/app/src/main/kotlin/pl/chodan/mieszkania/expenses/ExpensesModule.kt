package pl.chodan.mieszkania.expenses

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.ExpensesApi
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map
import pl.chodan.mieszkania.ui.format.toApiMonth

@Module
@InstallIn(SingletonComponent::class)
object ExpensesModule {

    @Provides
    fun provideLoadExpenses(api: ExpensesApi): LoadExpenses = LoadExpenses { month ->
        apiCall { api.getExpenses(toApiMonth(month)) }.map { it.toExpenseItems() }
    }

    @Provides
    fun provideGenerateExpenses(api: ExpensesApi): GenerateExpenses = GenerateExpenses { month ->
        apiCall { api.generateExpensesFromTemplates(toApiMonth(month)) }
    }

    @Provides
    fun provideCreateExpense(api: ExpensesApi): CreateExpense = CreateExpense { values, scopeIds ->
        apiCall { api.createExpense(values.toNewExpenseDto(scopeIds)) }.map {}
    }

    @Provides
    fun provideConfirmExpense(api: ExpensesApi): ConfirmExpense = ConfirmExpense { confirmation ->
        apiCall { api.confirmExpense(confirmation.toConfirmationDto()) }
    }

    @Provides
    fun provideUpdateExpense(api: ExpensesApi): UpdateExpense = UpdateExpense { expenseId, values ->
        apiCall { api.updateExpense(values.toUpdateDto(expenseId)) }
    }

    @Provides
    fun provideDeleteExpense(api: ExpensesApi): DeleteExpense = DeleteExpense { expenseId ->
        apiCall { api.deleteExpense(expenseId) }
    }
}
