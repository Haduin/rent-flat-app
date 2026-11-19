package pl.chodan.mieszkania.ui

import androidx.annotation.StringRes

/** String resources for one noun in its three Polish count forms: 1 pokój, 2 pokoje, 5 pokoi. */
class PolishForms(@StringRes val one: Int, @StringRes val few: Int, @StringRes val many: Int)

// Not <plurals>: Android picks the plural form by the device locale, so on an English device "few" (2 pokoje) never appears.
@StringRes
fun PolishForms.forCount(count: Int): Int = when {
    1 == count -> one
    count % 10 in 2..4 && count % 100 !in 12..14 -> few
    else -> many
}
