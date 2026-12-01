package ru.mtuci.drivenext.presentation.rental

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.databinding.FragmentBookingDetailsBinding
import ru.mtuci.drivenext.domain.RentalPricing
import ru.mtuci.drivenext.presentation.catalog.CarImageLoader

class BookingDetailsFragment : Fragment(R.layout.fragment_booking_details) {
    private val model: BookingViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentBookingDetailsBinding.bind(view)
        val images = CarImageLoader(viewLifecycleOwner.lifecycleScope)
        var image: kotlinx.coroutines.Job? = null
        b.back.setOnClickListener { parentFragmentManager.popBackStack() }
        b.retry.setOnClickListener { model.load() }
        b.action.setOnClickListener { model.cancel() }
        model.cancelled.observe(viewLifecycleOwner) { if (it && !parentFragmentManager.isStateSaved) parentFragmentManager.popBackStack() }
        model.cancelError.observe(viewLifecycleOwner) {
            if (it) {
                model.cancelError.value = false
                MaterialAlertDialogBuilder(requireContext()).setMessage(R.string.rental_cancel_error)
                    .setPositiveButton(android.R.string.ok, null).show()
            }
        }
        fun render() {
            val row = model.booking.value
            val failed = model.failed.value == true || (model.loaded.value == true && row == null)
            b.progress.isVisible = model.loaded.value != true || model.saving.value == true
            b.content.isVisible = row != null
            b.error.isVisible = failed; b.error.setText(R.string.catalog_load_error)
            b.retry.isVisible = failed
            b.action.isVisible = row?.active() == true
            b.action.isEnabled = model.saving.value != true
            row?.let {
                b.title.text = getString(R.string.rental_booking_title, it.id)
                b.carSummary.model.text = it.model; b.carSummary.brand.text = it.brand
                b.carSummary.price.text = getString(R.string.rental_daily_price, RentalFormat.money(it.dailyPrice.toBigDecimal()))
                image?.cancel(); image = images.load(it.imageUrl, b.carSummary.photo)
                b.start.text = RentalFormat.date(it.start); b.end.text = RentalFormat.date(it.end)
                b.address.text = it.address; b.driver.text = it.driverName; b.license.text = it.licenseNumber
                b.status.setText(RentalFormat.status(it))
                val cost = RentalPricing.calculate(it.start, it.end, it.dailyPrice.toBigDecimal(), it.dailyInsurance.toBigDecimal(), it.deposit.toBigDecimal())
                b.rentLabel.text = getString(R.string.rental_rent, cost.days)
                b.insuranceLabel.text = getString(R.string.rental_insurance, cost.days)
                b.rentCost.text = RentalFormat.money(cost.rent); b.insuranceCost.text = RentalFormat.money(cost.insurance)
                b.total.text = RentalFormat.money(cost.total); b.deposit.text = RentalFormat.money(cost.deposit)
            }
        }
        model.booking.observe(viewLifecycleOwner) { render() }; model.loaded.observe(viewLifecycleOwner) { render() }
        model.failed.observe(viewLifecycleOwner) { render() }; model.saving.observe(viewLifecycleOwner) { render() }
    }
    companion object { fun create(id: Long) = BookingDetailsFragment().apply { arguments = bundleOf("booking_id" to id) } }
}
