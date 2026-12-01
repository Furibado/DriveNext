package ru.mtuci.drivenext.presentation.rental

import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ru.mtuci.drivenext.MainActivity
import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.databinding.FragmentCheckoutBinding
import ru.mtuci.drivenext.domain.RentalPricing
import ru.mtuci.drivenext.presentation.catalog.CarImageLoader
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class CheckoutFragment : Fragment(R.layout.fragment_checkout) {
    private val model: RentalViewModel by viewModels()
    private var openingSuccess = false
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentCheckoutBinding.bind(view)
        val images = CarImageLoader(viewLifecycleOwner.lifecycleScope)
        var photo: kotlinx.coroutines.Job? = null
        b.driver.setText(model.driverName); b.license.setText(model.licenseNumber)
        val back = object : OnBackPressedCallback(false) { override fun handleOnBackPressed() = Unit }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, back)
        fun updateCost() {
            val details = model.state.value?.details
            val start = model.start.value!!; val end = model.end.value!!
            b.start.text = RentalFormat.date(start); b.end.text = RentalFormat.date(end)
            val datesValid = start >= System.currentTimeMillis() && end > start
            val driverValid = model.driverName.isNotBlank() && Regex("[0-9]{10}").matches(model.licenseNumber)
            val quote = if (datesValid && details != null) RentalPricing.calculate(start, end,
                details.car.pricePerDay, details.insurancePerDay, details.deposit) else null
            b.rentLabel.text = getString(R.string.rental_rent, quote?.days ?: 0L)
            b.insuranceLabel.text = getString(R.string.rental_insurance, quote?.days ?: 0L)
            b.rentCost.text = quote?.let { RentalFormat.money(it.rent) }.orEmpty()
            b.insuranceCost.text = quote?.let { RentalFormat.money(it.insurance) }.orEmpty()
            b.total.text = quote?.let { RentalFormat.money(it.total) }.orEmpty()
            b.deposit.text = details?.let { RentalFormat.money(it.deposit) }.orEmpty()
            b.action.isEnabled = datesValid && driverValid && details != null &&
                model.state.value?.saving != true && model.state.value?.loading != true && model.driverReady.value == true
            if (!datesValid && details != null) {
                b.error.setText(R.string.rental_invalid_dates); b.error.isVisible = true
            } else if (model.state.value?.failed != true) b.error.isVisible = false
        }
        fun updateVisibility() {
            val state = model.state.value!!
            val ready = model.driverReady.value == true
            b.progress.isVisible = state.loading || state.saving || (!ready && !state.failed)
            b.content.isVisible = state.details != null && !state.loading && !state.failed && ready
            b.driverFields.isVisible = ready && model.needsDriverInput
        }
        model.driverReady.observe(viewLifecycleOwner) { updateVisibility(); updateCost() }
        b.driver.doAfterTextChanged { model.driverName = it.toString(); updateCost() }
        b.license.doAfterTextChanged { model.licenseNumber = it.toString(); updateCost() }
        b.start.setOnClickListener { pickDate(true) }; b.end.setOnClickListener { pickDate(false) }
        b.back.setOnClickListener { parentFragmentManager.popBackStack() }
        b.retry.setOnClickListener { model.load(); model.loadDriver() }
        b.action.setOnClickListener { model.book() }
        model.start.observe(viewLifecycleOwner) { updateCost() }
        model.end.observe(viewLifecycleOwner) { updateCost() }
        model.bookingId.observe(viewLifecycleOwner) { id ->
            if (id != null) openSuccess(id)
        }
        model.bookingError.observe(viewLifecycleOwner) { failed ->
            if (failed) {
                model.bookingError.value = false
                MaterialAlertDialogBuilder(requireContext()).setMessage(R.string.rental_booking_error)
                    .setPositiveButton(android.R.string.ok, null).show()
            }
        }
        model.state.observe(viewLifecycleOwner) { state ->
            back.isEnabled = state.saving
            b.back.isEnabled = !state.saving
            b.start.isEnabled = !state.saving; b.end.isEnabled = !state.saving
            b.driver.isEnabled = !state.saving; b.license.isEnabled = !state.saving
            updateVisibility()
            b.error.isVisible = state.failed; b.error.setText(R.string.catalog_load_error)
            b.retry.isVisible = state.failed
            if (b.driver.text.toString() != model.driverName) b.driver.setText(model.driverName)
            if (b.license.text.toString() != model.licenseNumber) b.license.setText(model.licenseNumber)
            state.details?.let { d ->
                b.carSummary.model.text = d.car.model; b.carSummary.brand.text = d.car.brand
                b.carSummary.price.text = getString(R.string.rental_daily_price, RentalFormat.money(d.car.pricePerDay))
                b.address.text = d.address
                photo?.cancel(); photo = images.load(d.car.imageUrl, b.carSummary.photo)
            }
            updateCost()
        }
        model.loadDriver()
        // Переподключаем listeners к календарю после поворота, не открывая второй диалог.
        for (isStart in listOf(true, false)) {
            @Suppress("UNCHECKED_CAST")
            (childFragmentManager.findFragmentByTag("date_$isStart") as? MaterialDatePicker<Long>)?.let { attachDate(it, isStart) }
            (childFragmentManager.findFragmentByTag("time_$isStart") as? MaterialTimePicker)?.let { attachTime(it, isStart) }
        }
    }
    override fun onResume() {
        super.onResume()
        model.bookingId.value?.let { openSuccess(it) }
    }
    private fun openSuccess(id: Long) {
        if (!openingSuccess && !parentFragmentManager.isStateSaved) {
            openingSuccess = true
            (requireActivity() as MainActivity).openBookingSuccess(id)
        }
    }
    private fun pickDate(isStart: Boolean) {
        if (childFragmentManager.findFragmentByTag("date_$isStart") != null) return
        val old = if (isStart) model.start.value!! else model.end.value!!
        val date = Instant.ofEpochMilli(old).atZone(ZoneId.systemDefault()).toLocalDate()
        val today = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(if (isStart) R.string.rental_pick_start else R.string.rental_pick_end)
            .setSelection(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            .setCalendarConstraints(CalendarConstraints.Builder().setValidator(DateValidatorPointForward.from(today)).build())
            .build()
        attachDate(picker, isStart); picker.show(childFragmentManager, "date_$isStart")
    }
    private fun attachDate(picker: MaterialDatePicker<Long>, isStart: Boolean) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener { utc ->
            val date = Instant.ofEpochMilli(utc).atZone(ZoneOffset.UTC).toLocalDate()
            requireArguments().putLong("pending_date_$isStart", date.toEpochDay())
            val old = Instant.ofEpochMilli(if (isStart) model.start.value!! else model.end.value!!).atZone(ZoneId.systemDefault())
            val time = MaterialTimePicker.Builder().setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(old.hour).setMinute(old.minute).setTitleText(R.string.rental_time).build()
            attachTime(time, isStart); time.show(childFragmentManager, "time_$isStart")
        }
    }
    private fun attachTime(picker: MaterialTimePicker, isStart: Boolean) {
        picker.clearOnPositiveButtonClickListeners()
        picker.addOnPositiveButtonClickListener {
            val date = LocalDate.ofEpochDay(requireArguments().getLong("pending_date_$isStart"))
            model.setDate(isStart, date.atTime(picker.hour, picker.minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        }
    }
    companion object { fun create(id: String) = CheckoutFragment().apply { arguments = bundleOf("car_id" to id) } }
}
