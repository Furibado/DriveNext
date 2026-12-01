package ru.mtuci.drivenext.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookings")
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String, val carId: String, val brand: String, val model: String, val imageUrl: String,
    val dailyPrice: String, val dailyInsurance: String, val deposit: String,
    val address: String, val start: Long, val end: Long, val driverName: String, val licenseNumber: String,
    val cancelled: Boolean = false,
    val cancelledAt: Long? = null,
    // Один ключ формы не допускает повторную бронь при повторной доставке результата/перезапуске View.
    val requestId: String
) {
    fun active(now: Long = System.currentTimeMillis()) = !cancelled && end > now
}
