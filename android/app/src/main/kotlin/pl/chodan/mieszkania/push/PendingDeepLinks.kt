package pl.chodan.mieszkania.push

import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A tapped notification waiting for the shell. It outlives the shell, so a tap while logged out applies after login. */
@Singleton
class PendingDeepLinks @Inject constructor() {

    private val mutablePaymentsMonth = MutableStateFlow<YearMonth?>(null)

    /** The month whose payments are to be opened, or null when nothing is waiting. */
    val paymentsMonth: StateFlow<YearMonth?> = mutablePaymentsMonth.asStateFlow()

    fun openPayments(month: YearMonth) {
        mutablePaymentsMonth.value = month
    }

    fun consume() {
        mutablePaymentsMonth.value = null
    }
}
