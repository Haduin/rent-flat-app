package pl.chodan.mieszkania.ui.format

import java.math.BigDecimal
import java.math.RoundingMode

private const val NBSP = ' '
private const val DECIMAL_COMMA = ','
private const val GROUP_SIZE = 3
private const val GROSZE_PER_ZLOTY = 100.0

/**
 * "1 234,56 zł" with NBSP spaces on every device language. Unlike web `Intl`, 4-digit amounts are grouped too,
 * so the formatter does not depend on `Locale` data.
 */
fun formatPln(amount: Double): String {
    val (sign, integer, fraction) = splitAmount(amount)
    return "$sign${integer.reversed().chunked(GROUP_SIZE).joinToString("$NBSP").reversed()}$DECIMAL_COMMA$fraction${NBSP}zł"
}

/** "1500,00": the text an amount field opens with, accepted unchanged by [pl.chodan.mieszkania.ui.form.filterAmountInput]. */
fun amountPrefillText(amount: Double): String {
    val (sign, integer, fraction) = splitAmount(amount)
    return "$sign$integer$DECIMAL_COMMA$fraction"
}

/**
 * The amount in whole grosze. Money is summed and compared in grosze, because Double arithmetic drifts
 * (1234.56 - 450.45 is 784.1099999999999, which would reject an entered 784,11).
 */
fun toGrosze(amount: Double): Long = Math.round(amount * GROSZE_PER_ZLOTY)

fun fromGrosze(grosze: Long): Double = grosze / GROSZE_PER_ZLOTY

private fun splitAmount(amount: Double): Triple<String, String, String> {
    val rounded = BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP)
    val sign = if (0 > rounded.signum()) "-" else ""
    val (integer, fraction) = rounded.abs().toPlainString().split('.')
    return Triple(sign, integer, fraction)
}
