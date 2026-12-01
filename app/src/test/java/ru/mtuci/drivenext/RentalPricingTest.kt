package ru.mtuci.drivenext

import org.junit.Assert.*
import org.junit.Test
import ru.mtuci.drivenext.domain.RentalPricing
import java.math.BigDecimal

class RentalPricingTest {
    private val day = 86_400_000L
    @Test fun threeDaysMatchTheMockupAndDepositIsSeparate() {
        val quote = RentalPricing.calculate(0, 3 * day, BigDecimal("2500"), BigDecimal("300"), BigDecimal("15000"))
        assertEquals(3L, quote.days)
        assertEquals(BigDecimal("7500.00"), quote.rent)
        assertEquals(BigDecimal("900.00"), quote.insurance)
        assertEquals(BigDecimal("8400.00"), quote.total)
        assertEquals(BigDecimal("15000"), quote.deposit)
    }
    @Test fun partialDayRoundsUpButExactDayDoesNot() {
        assertEquals(1L, RentalPricing.calculate(0, day, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO).days)
        assertEquals(2L, RentalPricing.calculate(0, day + 1, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO).days)
    }
    @Test fun fractionalPricesDoNotLoseKopeks() {
        val quote = RentalPricing.calculate(0, 3 * day, BigDecimal("1000.10"), BigDecimal("10.15"), BigDecimal.ZERO)
        assertEquals(BigDecimal("3030.75"), quote.total)
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsReversedDates() {
        RentalPricing.calculate(day, 0, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO)
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsSameDate() {
        RentalPricing.calculate(day, day, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ZERO)
    }
    @Test(expected = IllegalArgumentException::class) fun rejectsNegativeInsurance() {
        RentalPricing.calculate(0, day, BigDecimal.ONE, BigDecimal("-1"), BigDecimal.ZERO)
    }
}
