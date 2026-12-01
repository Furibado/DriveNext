package ru.mtuci.drivenext.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalDao {
    @Query("SELECT * FROM favorites WHERE userId = :userId ORDER BY brand, model, carId")
    fun favorites(userId: String): Flow<List<FavoriteEntity>>
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE userId = :userId AND carId = :carId)")
    fun isFavorite(userId: String, carId: String): Flow<Boolean>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFavorite(favorite: FavoriteEntity)
    @Query("DELETE FROM favorites WHERE userId = :userId AND carId = :carId")
    suspend fun removeFavorite(userId: String, carId: String)
    @Query("SELECT * FROM bookings WHERE userId = :userId ORDER BY start DESC")
    fun bookings(userId: String): Flow<List<BookingEntity>>
    @Query("SELECT * FROM bookings WHERE userId = :userId AND id = :id")
    fun booking(userId: String, id: Long): Flow<BookingEntity?>
    @Query("SELECT * FROM bookings WHERE userId = :userId AND requestId = :requestId LIMIT 1")
    suspend fun byRequest(userId: String, requestId: String): BookingEntity?
    @Insert
    suspend fun insertBooking(booking: BookingEntity): Long
    @Query("UPDATE bookings SET cancelled = 1, cancelledAt = :now WHERE userId = :userId AND id = :id AND cancelled = 0 AND end > :now")
    suspend fun cancel(userId: String, id: Long, now: Long): Int

    @Transaction
    suspend fun createOnce(booking: BookingEntity): Long =
        byRequest(booking.userId, booking.requestId)?.id ?: insertBooking(booking)
}
