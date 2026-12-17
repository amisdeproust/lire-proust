package fr.samp.proustreader.ui

import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Nombre décimal à la française (« 1,52 »), arrondi à [decimals] chiffres : remplace
 * `String.format`, propre à la JVM.
 */
fun formatFrenchDecimal(value: Float, decimals: Int): String {
    var factor = 1L
    repeat(decimals) { factor *= 10 }
    val scaled = (abs(value.toDouble()) * factor).roundToLong()
    val integerPart = scaled / factor
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    if (decimals == 0) return sign + integerPart
    val fraction = (scaled % factor).toString().padStart(decimals, '0')
    return "$sign$integerPart,$fraction"
}
