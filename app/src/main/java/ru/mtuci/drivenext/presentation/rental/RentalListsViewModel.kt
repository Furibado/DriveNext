package ru.mtuci.drivenext.presentation.rental

import android.app.Application
import androidx.lifecycle.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.mtuci.drivenext.DriveNextApp
import ru.mtuci.drivenext.data.local.BookingEntity
import ru.mtuci.drivenext.domain.Car

class RentalListsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as DriveNextApp).container.rentalRepository
    val favorites = MutableLiveData<List<Car>>()
    val bookings = MutableLiveData<List<BookingEntity>>()
    val failed = MutableLiveData(false)
    val loadingBookings = MutableLiveData(false)
    private var request: kotlinx.coroutines.Job? = null
    fun load(favoriteList: Boolean) {
        request?.cancel()
        failed.value = false
        if (!favoriteList) loadingBookings.value = true
        request = viewModelScope.launch {
            try {
                if (favoriteList) repository.favorites().collect { favorites.value = it }
                else bookings.value = repository.bookings()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed.value = true
            } finally {
                if (!favoriteList && currentCoroutineContext().isActive) {
                    loadingBookings.value = false
                }
            }
        }
    }
}

class BookingViewModel(application: Application, saved: SavedStateHandle) : AndroidViewModel(application) {
    private val repository = (application as DriveNextApp).container.rentalRepository
    private val id: Long = checkNotNull(saved["booking_id"])
    val booking = MutableLiveData<BookingEntity?>()
    val loaded = MutableLiveData(false)
    val failed = MutableLiveData(false)
    val saving = MutableLiveData(false)
    val cancelled = MutableLiveData(false)
    val cancelError = MutableLiveData(false)
    private var request: kotlinx.coroutines.Job? = null
    init { load() }
    fun load() {
        request?.cancel(); failed.value = false; loaded.value = false
        request = viewModelScope.launch {
            try {
                booking.value = repository.booking(id)
                loaded.value = true
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed.value = true
                loaded.value = true
            }
        }
    }
    fun cancel() {
        if (saving.value == true) return
        saving.value = true
        viewModelScope.launch {
            try { repository.cancel(id); cancelled.value = true }
            catch (error: CancellationException) { throw error }
            catch (_: Exception) { cancelError.value = true }
            finally { saving.value = false }
        }
    }
}
