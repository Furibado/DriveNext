package ru.mtuci.drivenext.data.local

import androidx.room.Entity
import ru.mtuci.drivenext.domain.Car

@Entity(tableName = "favorites", primaryKeys = ["userId", "carId"])
data class FavoriteEntity(val userId: String, val carId: String, val brand: String, val model: String,
    val price: String, val transmission: String, val fuel: String, val imageUrl: String) {
    fun asCar() = Car(carId, brand, model, price.toBigDecimal(), transmission, fuel, imageUrl)
    companion object {
        fun from(userId: String, car: Car) = FavoriteEntity(userId, car.id, car.brand, car.model,
            car.pricePerDay.toPlainString(), car.transmission, car.fuelType, car.imageUrl)
    }
}
