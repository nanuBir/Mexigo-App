package com.mexigo.billing.core.model

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * All money is stored as integer paise and all quantities as milli-units.
 * Rounding is half-up away from zero, applied exactly once at each step.
 */
object Money {
    const val PAISE_PER_RUPEE = 100L
    const val MILLI = 1000L
    const val BASIS_POINTS = 10_000L

    private val symbols = DecimalFormatSymbols(Locale("en", "IN"))
    private val indianFormat = ThreadLocal.withInitial {
        DecimalFormat("#,##,##0.00", symbols).apply { roundingMode = RoundingMode.HALF_UP }
    }

    /** Parses "1,234.5", "₹ 1234.56" or "-12.345" into paise. */
    fun parseRupees(text: String): Long {
        val cleaned = text.replace("₹", "").replace(",", "").replace(" ", "").trim()
        require(cleaned.isNotEmpty()) { "empty amount" }
        return BigDecimal(cleaned)
            .setScale(2, RoundingMode.HALF_UP)
            .movePointRight(2)
            .longValueExact()
    }

    /** Formats paise with Indian digit grouping, e.g. 123456789 -> "12,34,567.89". */
    fun format(paise: Long, withSymbol: Boolean = true): String {
        val body = indianFormat.get()!!.format(BigDecimal.valueOf(paise, 2))
        return if (withSymbol) "₹$body" else body
    }

    /** rate (paise per unit) × quantity (milli-units) -> paise. */
    fun mul(ratePaise: Long, qtyMilli: Long): Long =
        divRoundHalfUp(BigInteger.valueOf(ratePaise).multiply(BigInteger.valueOf(qtyMilli)), BigInteger.valueOf(MILLI))

    /** Applies basis points, e.g. applyBp(10000, 1800) = 1800. */
    fun applyBp(paise: Long, bp: Int): Long =
        divRoundHalfUp(BigInteger.valueOf(paise).multiply(BigInteger.valueOf(bp.toLong())), BigInteger.valueOf(BASIS_POINTS))

    /** Computes value × numerator ÷ denominator with half-up rounding. */
    fun scaled(value: Long, numerator: Long, denominator: Long): Long =
        divRoundHalfUp(
            BigInteger.valueOf(value).multiply(BigInteger.valueOf(numerator)),
            BigInteger.valueOf(denominator),
        )

    /** Nearest rupee, half-up. */
    fun roundToRupee(paise: Long): Long =
        divRoundHalfUp(BigInteger.valueOf(paise), BigInteger.valueOf(PAISE_PER_RUPEE)) * PAISE_PER_RUPEE

    fun roundOff(paise: Long): Long = roundToRupee(paise) - paise

    /**
     * Splits [total] across [weights] with the largest-remainder method so the
     * parts sum exactly to [total]. Zero weights yield zero parts.
     */
    fun allocate(total: Long, weights: List<Long>): List<Long> {
        if (weights.isEmpty()) return emptyList()
        val weightSum = weights.sum()
        if (weightSum <= 0L) return List(weights.size) { 0L }

        val sign = if (total < 0) -1 else 1
        val absTotal = BigInteger.valueOf(abs(total))
        val weightSumB = BigInteger.valueOf(weightSum)
        val products = weights.map { absTotal.multiply(BigInteger.valueOf(it)) }
        val base = products.map { it.divide(weightSumB) }
        val assigned = base.fold(BigInteger.ZERO, BigInteger::add)
        val leftover = absTotal.subtract(assigned).toInt()

        val parts = base.map { it.toLong() }.toMutableList()
        val order = products.indices.sortedWith(
            compareByDescending<Int> { products[it].mod(weightSumB) }.thenBy { it },
        )
        repeat(leftover) { parts[order[it % order.size]] += 1L }

        return if (sign < 0) parts.map { -it } else parts
    }

    private fun divRoundHalfUp(numerator: BigInteger, denominator: BigInteger): Long {
        require(denominator.signum() > 0) { "denominator must be positive" }
        val negative = numerator.signum() < 0
        val abs = numerator.abs()
        val quotient = abs.divide(denominator)
        val remainder = abs.remainder(denominator)
        val rounded = if (remainder.shiftLeft(1) >= denominator) quotient + BigInteger.ONE else quotient
        return if (negative) -rounded.toLong() else rounded.toLong()
    }
}
