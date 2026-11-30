package pl.chodan.mieszkania.shell

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.entryProvider
import pl.chodan.mieszkania.apartments.ApartmentDetailScreen
import pl.chodan.mieszkania.apartments.ApartmentsScreen
import pl.chodan.mieszkania.contracts.ContractHistoryScreen
import pl.chodan.mieszkania.contracts.ContractsScreen
import pl.chodan.mieszkania.dashboard.DashboardNavigation
import pl.chodan.mieszkania.dashboard.DashboardScreen
import pl.chodan.mieszkania.expenses.ExpensesScreen
import pl.chodan.mieszkania.payments.PaymentsScreen
import pl.chodan.mieszkania.persons.PersonsScreen
import pl.chodan.mieszkania.templates.TemplatesScreen

/**
 * The single entry provider for every tab. Entries are remembered per back stack, so their content must read
 * changing shell state (such as the month) from [shell]'s flows, never from values captured here.
 */
fun shellEntryProvider(shell: ShellViewModel): (ShellKey) -> NavEntry<ShellKey> = entryProvider {
    entry<DashboardRoot> { DashboardScreen(hiltViewModel(), dashboardNavigation(shell)) }
    entry<ApartmentsRoot> { ApartmentsScreen(hiltViewModel(), onOpenApartment = { shell.push(ApartmentDetail(it)) }) }
    entry<PaymentsRoot> {
        val month by shell.month.collectAsStateWithLifecycle()
        PaymentsScreen(hiltViewModel(), month)
    }
    entry<ExpensesRoot> {
        val month by shell.month.collectAsStateWithLifecycle()
        ExpensesScreen(hiltViewModel(), month)
    }
    entry<ContractsRoot> {
        ContractsScreen(hiltViewModel(), onOpenHistory = { shell.push(ContractHistory(it.id, it.tenantName)) })
    }
    entry<TemplatesRoot> { TemplatesScreen(hiltViewModel()) }
    entry<PersonsRoot> { PersonsScreen(hiltViewModel()) }
    entry<ApartmentDetail> { key -> ApartmentDetailScreen(hiltViewModel(), key.apartmentId) }
    entry<ContractHistory> { key -> ContractHistoryScreen(hiltViewModel(), key.contractId, key.tenantName) }
}

private fun dashboardNavigation(shell: ShellViewModel) = DashboardNavigation(
    onOpenApartments = { shell.openMoreSection(ApartmentsRoot) },
    onOpenContracts = { shell.selectTab(Tab.Contracts) },
    onOpenPayments = { shell.selectTab(Tab.Payments) },
    onOpenExpenses = { shell.selectTab(Tab.Expenses) },
    onOpenApartment = { shell.push(ApartmentDetail(it)) },
)
