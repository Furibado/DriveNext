package ru.mtuci.drivenext.domain

import java.math.BigDecimal
import java.math.RoundingMode

data class RentalQuote(val days: Long, val rent: BigDecimal, val insurance: BigDecimal,
    val deposit: BigDecimal) {
    val total: BigDecimal get() = rent + insurance
}

object RentalPricing {
    fun calculate(start: Long, end: Long, daily: BigDecimal, insurance: BigDecimal, deposit: BigDecimal): RentalQuote {
        require(end > start) { "End must follow start" }
        require(daily.signum() > 0 && insurance.signum() >= 0 && deposit.signum() >= 0)
        val duration = Math.subtractExact(end, start)
        // Каждые начатые 24 часа оплачиваются как сутки. Депозит показывается отдельно.
        val days = 1 + (duration - 1) / 86_400_000L
        return RentalQuote(days, daily.multiply(BigDecimal(days)).setScale(2, RoundingMode.HALF_UP),
            insurance.multiply(BigDecimal(days)).setScale(2, RoundingMode.HALF_UP), deposit)
    }
}
