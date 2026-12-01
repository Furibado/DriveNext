package ru.mtuci.drivenext.presentation.rental

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.data.local.BookingEntity

internal object RentalFormat {
    fun money(value: BigDecimal): String = NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU"))
        .apply { maximumFractionDigits = 2 }.format(value) + " ₽"
    fun date(value: Long): String = DateTimeFormatter.ofPattern("HH:mm, d MMMM yyyy", Locale.forLanguageTag("ru"))
        .format(Instant.ofEpochMilli(value).atZone(ZoneId.systemDefault()))
    fun status(booking: BookingEntity) = when {
        booking.cancelled -> R.string.rental_cancelled
        !booking.active() -> R.string.rental_completed
        else -> R.string.rental_approved
    }
}
