package ru.mtuci.drivenext.presentation.rental

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.DiffUtil
import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.data.local.BookingEntity
import ru.mtuci.drivenext.databinding.FragmentBookingsBinding
import ru.mtuci.drivenext.databinding.ItemBookingBinding

class BookingsFragment : Fragment(R.layout.fragment_bookings) {
    private val model: RentalListsViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentBookingsBinding.bind(view)
        val adapter = BookingAdapter { booking ->
            parentFragmentManager.beginTransaction().replace(R.id.fragment_container,
                BookingDetailsFragment.create(booking.id)).addToBackStack(null).commit()
        }
        b.list.layoutManager = LinearLayoutManager(requireContext()); b.list.adapter = adapter
        b.back.setOnClickListener { parentFragmentManager.popBackStack() }
        b.retry.setOnClickListener { model.load(false) }
        fun render() {
            val rows = model.bookings.value
            val loading = model.loadingBookings.value == true
            b.progress.isVisible = loading
            b.error.isVisible = !loading && (model.failed.value == true || rows?.isEmpty() == true)
            b.error.setText(if (model.failed.value == true) R.string.catalog_load_error else R.string.rental_no_bookings)
            b.retry.isVisible = model.failed.value == true
            adapter.submitList(rows.orEmpty())
        }
        model.bookings.observe(viewLifecycleOwner) { render() }; model.failed.observe(viewLifecycleOwner) { render() }
        model.loadingBookings.observe(viewLifecycleOwner) { render() }
    }
    override fun onResume() { super.onResume(); model.load(false) }
}

private class BookingAdapter(private val open: (BookingEntity) -> Unit) : ListAdapter<BookingEntity, BookingAdapter.Holder>(
    object : DiffUtil.ItemCallback<BookingEntity>() {
        override fun areItemsTheSame(oldItem: BookingEntity, newItem: BookingEntity) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: BookingEntity, newItem: BookingEntity) = oldItem == newItem
    }) {
    class Holder(val b: ItemBookingBinding) : RecyclerView.ViewHolder(b.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(ItemBookingBinding.inflate(LayoutInflater.from(parent.context), parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) {
        val booking = getItem(position); val b = holder.b; val context = b.root.context
        b.name.text = context.getString(R.string.rental_car_name, booking.brand, booking.model)
        b.date.text = if (booking.active()) context.getString(R.string.rental_row_active, RentalFormat.date(booking.start))
            else context.getString(R.string.rental_row_finished, context.getString(RentalFormat.status(booking)), RentalFormat.date(booking.cancelledAt ?: booking.end))
        b.root.setOnClickListener { open(booking) }
    }
}
