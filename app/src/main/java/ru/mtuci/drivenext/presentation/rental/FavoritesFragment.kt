package ru.mtuci.drivenext.presentation.rental

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import ru.mtuci.drivenext.R
import ru.mtuci.drivenext.databinding.FragmentFavoritesBinding
import ru.mtuci.drivenext.presentation.catalog.CarAdapter
import ru.mtuci.drivenext.presentation.profile.bindMainNavigation

class FavoritesFragment : Fragment(R.layout.fragment_favorites) {
    private val model: RentalListsViewModel by viewModels()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentFavoritesBinding.bind(view)
        val adapter = CarAdapter(viewLifecycleOwner.lifecycleScope) { car, rent ->
            val target = if (rent) CheckoutFragment.create(car.id) else CarDetailsFragment.create(car.id, R.id.nav_favorites)
            parentFragmentManager.beginTransaction().replace(R.id.fragment_container, target).addToBackStack(null).commit()
        }
        b.list.layoutManager = LinearLayoutManager(requireContext()); b.list.adapter = adapter
        bindMainNavigation(b.navigation.bottomNavigation, R.id.nav_favorites)
        b.back.setOnClickListener { parentFragmentManager.popBackStack() }
        b.retry.setOnClickListener { model.load(true) }
        fun render() {
            val rows = model.favorites.value
            b.progress.isVisible = rows == null && model.failed.value != true
            b.error.isVisible = model.failed.value == true || rows?.isEmpty() == true
            b.error.setText(if (model.failed.value == true) R.string.catalog_load_error else R.string.rental_no_favorites)
            b.retry.isVisible = model.failed.value == true
            adapter.submitList(rows.orEmpty())
        }
        model.favorites.observe(viewLifecycleOwner) { render() }; model.failed.observe(viewLifecycleOwner) { render() }
        model.load(true)
    }
}
