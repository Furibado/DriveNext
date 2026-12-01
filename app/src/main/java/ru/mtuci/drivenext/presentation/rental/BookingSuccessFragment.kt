package ru.mtuci.drivenext.presentation.rental

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import ru.mtuci.drivenext.MainActivity
import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.databinding.FragmentBookingSuccessBinding

class BookingSuccessFragment : Fragment(R.layout.fragment_booking_success) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentBookingSuccessBinding.bind(view)
        b.home.setOnClickListener { (requireActivity() as MainActivity).openHome() }
        b.bookings.setOnClickListener { (requireActivity() as MainActivity).openBookings() }
    }
}
