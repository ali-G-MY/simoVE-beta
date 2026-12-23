package com.example.alert

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.model.VenezuelaGeoData

sealed interface LocationFetchResult {
    data class InsideVenezuela(val lat: Double, val lon: Double) : LocationFetchResult
    data class OutsideVenezuela(val lat: Double, val lon: Double) : LocationFetchResult
    data object PermissionDenied : LocationFetchResult
    data object Unavailable : LocationFetchResult
}

object CoarseLocationHelper {
    fun hasCoarsePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun readLastKnownCoarseLocation(context: Context): LocationFetchResult {
        if (!hasCoarsePermission(context)) return LocationFetchResult.PermissionDenied
        val manager = context.getSystemService(LocationManager::class.java)
            ?: return LocationFetchResult.Unavailable

        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER
        )

        var bestLocation: Location? = null
        for (provider in providers) {
            try {
                val loc = manager.getLastKnownLocation(provider) ?: continue
                if (bestLocation == null || loc.time > bestLocation.time) {
                    bestLocation = loc
                }
            } catch (_: SecurityException) {
                return LocationFetchResult.PermissionDenied
            } catch (_: Exception) {
                continue
            }
        }

        val loc = bestLocation ?: return LocationFetchResult.Unavailable
        val insideBounds = loc.latitude in (VenezuelaGeoData.MIN_LAT - 0.5)..(VenezuelaGeoData.MAX_LAT + 0.5) &&
            loc.longitude in (VenezuelaGeoData.MIN_LON - 0.5)..(VenezuelaGeoData.MAX_LON + 0.5)
        return if (insideBounds) {
            LocationFetchResult.InsideVenezuela(loc.latitude, loc.longitude)
        } else {
            LocationFetchResult.OutsideVenezuela(loc.latitude, loc.longitude)
        }
    }
}
