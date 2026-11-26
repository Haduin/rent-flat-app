package pl.chodan.mieszkania.ui

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R

/** String resources for one noun in its three Polish count forms: 1 pokój, 2 pokoje, 5 pokoi. */
class PolishForms(@StringRes val one: Int, @StringRes val few: Int, @StringRes val many: Int)

val ITEM_FORMS = PolishForms(R.string.items_count_one, R.string.items_count_few, R.string.items_count_many)
val APARTMENT_FORMS = PolishForms(R.string.apartments_count_one, R.string.apartments_count_few, R.string.apartments_count_many)
val ROOM_FORMS = PolishForms(R.string.rooms_count_one, R.string.rooms_count_few, R.string.rooms_count_many)

// Not <plurals>: Android picks the plural form by the device locale, so on an English device "few" (2 pokoje) never appears.
@StringRes
fun PolishForms.forCount(count: Int): Int = when {
    1 == count -> one
    count % 10 in 2..4 && count % 100 !in 12..14 -> few
    else -> many
}
