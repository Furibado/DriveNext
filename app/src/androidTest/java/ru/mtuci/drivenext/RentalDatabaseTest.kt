package ru.mtuci.drivenext

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import ru.mtuci.drivenext.data.local.*

@RunWith(AndroidJUnit4::class)
class RentalDatabaseTest {
    private lateinit var database: RentalDatabase
    private lateinit var dao: RentalDao
    @Before fun setup() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), RentalDatabase::class.java).build()
        dao = database.rentalDao()
    }
    @After fun close() { database.close() }
    @Test fun favoritesAreSeparatedByAccount() = runBlocking {
        val first = FavoriteEntity("user-a", "car", "Mercedes", "S 500", "2500", "A/T", "Бензин", "https://example.com/car.png")
        dao.saveFavorite(first); dao.saveFavorite(first.copy(userId = "user-b"))
        dao.removeFavorite("user-a", "car")
        Assert.assertTrue(dao.favorites("user-a").first().isEmpty())
        Assert.assertEquals(1, dao.favorites("user-b").first().size)
    }
    @Test fun bookingIsIdempotentAndCannotBeCancelledByAnotherAccount() = runBlocking {
        val end = System.currentTimeMillis() + 86_400_000
        val booking = BookingEntity(userId = "user-a", carId = "car", brand = "Mercedes", model = "S 500",
            imageUrl = "https://example.com/car.png", dailyPrice = "2500", dailyInsurance = "300", deposit = "15000",
            address = "Test address", start = end - 1000, end = end, driverName = "Test driver",
            licenseNumber = "1234567890", requestId = "form-1")
        val id = dao.createOnce(booking)
        Assert.assertEquals(id, dao.createOnce(booking))
        Assert.assertEquals(1, dao.bookings("user-a").first().size)
        Assert.assertNull(dao.booking("user-b", id).first())
        Assert.assertEquals(0, dao.cancel("user-b", id, System.currentTimeMillis()))
        Assert.assertEquals(1, dao.cancel("user-a", id, System.currentTimeMillis()))
        Assert.assertFalse(dao.booking("user-a", id).first()!!.active())
    }
    @Test fun completedBookingsCannotBeCancelled() = runBlocking {
        val booking = BookingEntity(userId = "user-a", carId = "car", brand = "Mercedes", model = "S 500",
            imageUrl = "https://example.com/car.png", dailyPrice = "2500", dailyInsurance = "300", deposit = "15000",
            address = "Test address", start = 0, end = 1000, driverName = "Test driver",
            licenseNumber = "1234567890", requestId = "past")
        val id = dao.createOnce(booking)
        Assert.assertEquals(0, dao.cancel("user-a", id, System.currentTimeMillis()))
        Assert.assertFalse(dao.booking("user-a", id).first()!!.active())
    }
}
