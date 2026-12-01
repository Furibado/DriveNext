package ru.mtuci.drivenext.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import ru.mtuci.drivenext.data.local.BookingEntity
import ru.mtuci.drivenext.data.local.FavoriteEntity
import ru.mtuci.drivenext.data.local.RentalDao
import ru.mtuci.drivenext.domain.Car
import ru.mtuci.drivenext.domain.CarDetails
import ru.mtuci.drivenext.domain.RentalPricing

internal class RentalRepository(private val dao: RentalDao, private val client: SupabaseClient) {
    fun userId(): String = checkNotNull(client.currentUserId) { "No active account" }
    fun favorites() = dao.favorites(userId()).map { rows -> rows.map { it.asCar() } }
    fun isFavorite(carId: String) = dao.isFavorite(userId(), carId)
    suspend fun setFavorite(car: Car, selected: Boolean) {
        val user = userId()
        if (selected) dao.saveFavorite(FavoriteEntity.from(user, car)) else dao.removeFavorite(user, car.id)
    }
    suspend fun bookings(): List<BookingEntity> = withContext(Dispatchers.IO) {
        val bookings = mutableListOf<BookingEntity>()
        var offset = 0
        while (true) {
            val rows = JSONArray(client.authorizedGet(
                "/rest/v1/bookings?select=*&order=start_at_ms.desc,id.desc&limit=100&offset=$offset"
            ))
            if (rows.length() == 0) break
            for (index in 0 until rows.length()) bookings.add(rows.getJSONObject(index).toBooking())
            offset += rows.length()
        }
        bookings
    }

    suspend fun booking(id: Long): BookingEntity? = withContext(Dispatchers.IO) {
        val rows = JSONArray(client.authorizedGet("/rest/v1/bookings?id=eq.$id&select=*&limit=1"))
        rows.optJSONObject(0)?.toBooking()
    }

    suspend fun book(details: CarDetails, start: Long, end: Long, name: String, license: String, requestId: String): Long {
        require(name.isNotBlank() && Regex("[0-9]{10}").matches(license))
        RentalPricing.calculate(start, end, details.car.pricePerDay, details.insurancePerDay, details.deposit)
        val payload = JSONObject()
            .put("p_car_id", details.car.id)
            .put("p_start_at_ms", start)
            .put("p_end_at_ms", end)
            .put("p_driver_name", name.trim())
            .put("p_license_number", license)
            .put("p_request_id", requestId)
        return bookingRpc("create_booking", payload).getLong("id")
    }

    suspend fun cancel(id: Long) {
        bookingRpc("cancel_booking", JSONObject().put("p_id", id))
    }

    private suspend fun bookingRpc(name: String, payload: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        client.withAccessToken { token -> client.json("/rest/v1/rpc/$name", "POST", payload, token) }
    }

    private fun JSONObject.toBooking(): BookingEntity {
        val imagePath = getString("image_path").split('/').joinToString("/") { Uri.encode(it) }
        val cancelledAt = if (isNull("cancelled_at_ms")) null else getLong("cancelled_at_ms")
        return BookingEntity(
            id = getLong("id"), userId = getString("user_id"), carId = getString("car_id"),
            brand = getString("brand"), model = getString("model"),
            imageUrl = "${SupabaseClient.BASE_URL}/storage/v1/object/public/car-images/$imagePath",
            dailyPrice = getString("daily_price"), dailyInsurance = getString("daily_insurance"),
            deposit = getString("deposit"), address = getString("address"),
            start = getLong("start_at_ms"), end = getLong("end_at_ms"),
            driverName = getString("driver_name"), licenseNumber = getString("license_number"),
            cancelled = cancelledAt != null, cancelledAt = cancelledAt, requestId = getString("request_id")
        )
    }
}
