package pl.chodan.mieszkania.shell

import androidx.navigation3.runtime.NavKey

// Not @Serializable: the stacks live in ShellViewModel, not in rememberNavBackStack, and process-death restore is out of scope.
sealed interface ShellKey : NavKey

data object DashboardRoot : ShellKey
data object PaymentsRoot : ShellKey
data object ExpensesRoot : ShellKey
data object ContractsRoot : ShellKey
data object ApartmentsRoot : ShellKey
data object TemplatesRoot : ShellKey
data object PersonsRoot : ShellKey

data class ApartmentDetail(val apartmentId: Int) : ShellKey

data class ContractHistory(val contractId: Int, val tenantName: String) : ShellKey

/** The bottom-bar tabs in bar order; [root] is where each stack starts. */
enum class Tab(val root: ShellKey) {
    Dashboard(DashboardRoot),
    Payments(PaymentsRoot),
    Expenses(ExpensesRoot),
    Contracts(ContractsRoot),
    More(ApartmentsRoot),
}

/** The sections of the Więcej sheet, each one a possible root of the More stack. */
val MORE_SECTIONS: List<ShellKey> = listOf(ApartmentsRoot, TemplatesRoot, PersonsRoot)
