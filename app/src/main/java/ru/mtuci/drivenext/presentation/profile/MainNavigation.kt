package ru.mtuci.drivenext.presentation.profile

import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import ru.mtuci.drivenext.MainActivity
import ru.mtuci.drivenext.R

internal fun Fragment.bindMainNavigation(navigation: BottomNavigationView, selected: Int) {
    navigation.isItemActiveIndicatorEnabled = false
    navigation.selectedItemId = selected
    navigation.setOnItemSelectedListener { item ->
        when (item.itemId) {
            R.id.nav_home -> { (requireActivity() as MainActivity).openHome(); true }
            R.id.nav_settings -> { (requireActivity() as MainActivity).openSettings(); true }
            R.id.nav_favorites -> { (requireActivity() as MainActivity).openFavorites(); true }
            else -> false
        }
    }
}
