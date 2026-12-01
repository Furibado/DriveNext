package ru.mtuci.drivenext.presentation.rental

import android.app.Application
import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import ru.mtuci.drivenext.DriveNextApp
import ru.mtuci.drivenext.domain.CarDetails
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class RentalState(val details: CarDetails? = null, val loading: Boolean = true,
    val failed: Boolean = false, val saving: Boolean = false)

class RentalViewModel(application: Application, private val saved: SavedStateHandle) : AndroidViewModel(application) {
    private val container = (application as DriveNextApp).container
    private val cars = container.carRepository
    private val rentals = container.rentalRepository
    private val carId: String = checkNotNull(saved["car_id"])
    val state = MutableLiveData(RentalState())
    val favorite = MutableLiveData(false)
    val favoriteError = MutableLiveData(false)
    val bookingError = MutableLiveData(false)
    val bookingId: MutableLiveData<Long?> = saved.getLiveData("booking_id", null)
    val start: LiveData<Long> = saved.getLiveData("start", LocalDate.now().plusDays(1).atTime(8, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    val end: LiveData<Long> = saved.getLiveData("end", start.value!! + 3 * 86_400_000L)
    var driverName: String
        get() = saved["driver_name"] ?: ""
        set(value) { saved["driver_name"] = value }
    var licenseNumber: String
        get() = saved["license_number"] ?: ""
        set(value) { saved["license_number"] = value }
    private val requestId: String = saved.get<String>("request_id") ?: UUID.randomUUID().toString().also { saved["request_id"] = it }
    val needsDriverInput: Boolean get() = saved["needs_driver"] ?: true
    val driverReady = MutableLiveData(saved.get<Boolean>("driver_loaded") == true)
    private var driverLoading = false
    private var toggling = false

    init {
        load()
        viewModelScope.launch {
            rentals.isFavorite(carId).catch { favoriteError.value = true }.collect { favorite.value = it }
        }
    }
    fun load() {
        if (state.value!!.saving) return
        state.value = state.value!!.copy(loading = true, failed = false)
        viewModelScope.launch {
            try { state.value = RentalState(cars.getDetails(carId), loading = false) }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { state.value = RentalState(loading = false, failed = true) }
        }
    }
    fun loadDriver() {
        if (saved.get<Boolean>("driver_loaded") == true || driverLoading) return
        driverLoading = true
        driverReady.value = false
        viewModelScope.launch {
            try {
                val profile = container.profileRepository.getProfile()
                if (driverName.isBlank()) driverName = profile.driverName
                if (licenseNumber.isBlank()) licenseNumber = profile.licenseNumber
                saved["needs_driver"] = driverName.isBlank() || !Regex("[0-9]{10}").matches(licenseNumber)
                saved["driver_loaded"] = true
                state.value = state.value!!.copy()
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { /* Если данные недоступны, остаётся ручное заполнение. */ }
            finally {
                driverLoading = false
                driverReady.value = true
            }
        }
    }
    fun toggleFavorite() {
        val car = state.value?.details?.car ?: return
        if (toggling) return
        toggling = true
        viewModelScope.launch {
            try { rentals.setFavorite(car, favorite.value != true) }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { favoriteError.value = true }
            finally { toggling = false }
        }
    }
    fun setDate(isStart: Boolean, value: Long) { saved[if (isStart) "start" else "end"] = value }
    fun book() {
        val current = state.value!!
        val details = current.details ?: return
        if (current.saving || bookingId.value != null) return
        state.value = current.copy(saving = true)
        viewModelScope.launch {
            try {
                bookingId.value = rentals.book(details, start.value!!, end.value!!, driverName,
                    licenseNumber, requestId)
            } catch (error: CancellationException) { throw error }
            catch (_: Exception) { bookingError.value = true }
            finally { state.value = state.value!!.copy(saving = false) }
        }
    }
}
