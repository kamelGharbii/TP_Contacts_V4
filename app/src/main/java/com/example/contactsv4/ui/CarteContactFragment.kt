package com.example.contactsv4.ui

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import com.example.contactsv4.R
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.card.MaterialCardView

class CarteContactFragment : Fragment(R.layout.fragment_carte_contact) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val name = arguments?.getString(ARG_NAME).orEmpty().ifEmpty { getString(R.string.title_carte) }
        val lat = arguments?.getDouble(ARG_LAT, Double.NaN) ?: Double.NaN
        val lon = arguments?.getDouble(ARG_LON, Double.NaN) ?: Double.NaN

        (activity as? MainActivity)?.updateToolbarTitle(name)

        val mapContainer = view.findViewById<View>(R.id.mapContainer)
        val cardError = view.findViewById<MaterialCardView>(R.id.cardMapError)

        val isValid = !lat.isNaN() && !lon.isNaN() && lat in -90.0..90.0 && lon in -180.0..180.0
        if (!isValid) {
            mapContainer.visibility = View.GONE
            cardError.visibility = View.VISIBLE
            return
        }

        mapContainer.visibility = View.VISIBLE
        cardError.visibility = View.GONE

        val mapFragment = childFragmentManager.findFragmentById(R.id.mapContainer) as? SupportMapFragment
        mapFragment?.getMapAsync { googleMap ->
            val position = LatLng(lat, lon)
            googleMap.clear()
            googleMap.addMarker(
                MarkerOptions()
                    .position(position)
                    .title(name)
            )
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 14f))
        }
    }

    override fun onResume() {
        super.onResume()
        val name = arguments?.getString(ARG_NAME).orEmpty().ifEmpty { getString(R.string.title_carte) }
        (activity as? MainActivity)?.updateToolbarTitle(name)
    }

    companion object {
        private const val ARG_NAME = "arg_name"
        private const val ARG_LAT = "arg_lat"
        private const val ARG_LON = "arg_lon"

        fun newInstance(name: String, latitude: Double?, longitude: Double?): CarteContactFragment {
            return CarteContactFragment().apply {
                arguments = bundleOf(
                    ARG_NAME to name,
                    ARG_LAT to (latitude ?: Double.NaN),
                    ARG_LON to (longitude ?: Double.NaN)
                )
            }
        }
    }
}
