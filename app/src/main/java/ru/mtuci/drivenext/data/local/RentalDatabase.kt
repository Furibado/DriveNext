package ru.mtuci.drivenext.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FavoriteEntity::class, BookingEntity::class], version = 1, exportSchema = true)
abstract class RentalDatabase : RoomDatabase() {
    abstract fun rentalDao(): RentalDao
    companion object {
        @Volatile private var instance: RentalDatabase? = null
        fun get(context: Context): RentalDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, RentalDatabase::class.java,
                "drivenext_rentals.db").build().also { instance = it }
        }
    }
}
