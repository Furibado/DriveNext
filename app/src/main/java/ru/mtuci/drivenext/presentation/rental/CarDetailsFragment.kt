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
import ru.mtuci.drivenext.databinding.FragmentCarDetailsBinding
import ru.mtuci.drivenext.presentation.catalog.CarImageLoader
import ru.mtuci.drivenext.presentation.profile.bindMainNavigation

class CarDetailsFragment : Fragment(R.layout.fragment_car_details) {
    private val model: RentalViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentCarDetailsBinding.bind(view)
        val images = CarImageLoader(viewLifecycleOwner.lifecycleScope)
        var photo: kotlinx.coroutines.Job? = null
        b.back.setOnClickListener { parentFragmentManager.popBackStack() }
        b.favorite.setOnClickListener { model.toggleFavorite() }
        b.retry.setOnClickListener { model.load() }
        b.book.setOnClickListener {
            parentFragmentManager.beginTransaction().replace(R.id.fragment_container,
                CheckoutFragment.create(requireArguments().getString("car_id")!!)).addToBackStack(null).commit()
        }
        bindMainNavigation(b.navigation.bottomNavigation, requireArguments().getInt("selected_tab", R.id.nav_home))
        model.favorite.observe(viewLifecycleOwner) { favorite ->
            b.favorite.setImageResource(if (favorite) R.drawable.rental_heart_filled else R.drawable.rental_heart)
            b.favorite.contentDescription = getString(if (favorite) R.string.rental_remove_favorite else R.string.rental_add_favorite)
        }
        model.favoriteError.observe(viewLifecycleOwner) {
            if (it) {
                model.favoriteError.value = false
                MaterialAlertDialogBuilder(requireContext()).setMessage(if (model.favorite.value == true) R.string.rental_remove_favorite_error else R.string.rental_favorite_error)
                    .setPositiveButton(android.R.string.ok, null).show()
            }
        }
        model.state.observe(viewLifecycleOwner) { state ->
            b.progress.isVisible = state.loading
            b.content.isVisible = state.details != null && !state.loading && !state.failed
            b.error.isVisible = state.failed; b.error.setText(R.string.catalog_load_error)
            b.retry.isVisible = state.failed
            b.book.isEnabled = state.details != null && !state.loading && !state.failed
            b.favorite.isEnabled = b.book.isEnabled
            state.details?.let { details ->
                b.carName.text = getString(R.string.rental_car_name, details.car.brand, details.car.model)
                b.address.text = details.address; b.description.text = details.description
                b.price.text = getString(R.string.rental_daily_price, RentalFormat.money(details.car.pricePerDay))
                photo?.cancel(); photo = images.load(details.car.imageUrl, b.photo)
                b.photo.setOnClickListener { photo?.cancel(); photo = images.load(details.car.imageUrl, b.photo) }
            }
        }
    }
    companion object {
        fun create(id: String, tab: Int = R.id.nav_home) = CarDetailsFragment().apply {
            arguments = bundleOf("car_id" to id, "selected_tab" to tab)
        }
    }
}
