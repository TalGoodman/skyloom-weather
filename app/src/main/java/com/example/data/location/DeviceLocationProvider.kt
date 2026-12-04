package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val adminRegion: String?,
    val country: String?
)

class DeviceLocationProvider(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentDeviceLocation(): ResolvedDeviceLocation? {
        if (!hasCoarseLocationPermission()) return null

        val location = fetchCurrentFix() ?: fetchLastKnownFix() ?: return null
        val place = reverseGeocode(location.latitude, location.longitude)
        return ResolvedDeviceLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            cityName = place.first,
            adminRegion = place.second,
            country = place.third
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchCurrentFix(): Location? = withTimeoutOrNull(8_000L) {
        val tokenSource = CancellationTokenSource()
        try {
            fusedClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                tokenSource.token
            ).awaitOrNull()
        } finally {
            tokenSource.cancel()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchLastKnownFix(): Location? = withTimeoutOrNull(3_000L) {
        fusedClient.lastLocation.awaitOrNull()
    }

    private suspend fun reverseGeocode(
        latitude: Double,
        longitude: Double
    ): Triple<String, String?, String?> = withContext(Dispatchers.IO) {
        val fallbackName = String.format(Locale.US, "%.2f°, %.2f°", latitude, longitude)
        if (!Geocoder.isPresent()) {
            return@withContext Triple("Current Location", null, fallbackName)
        }
        val geocoder = Geocoder(context, Locale.getDefault())
        runCatching {
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { addresses ->
                        if (cont.isActive) cont.resume(addresses.firstOrNull())
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
            if (address != null) {
                val city = address.locality
                    ?: address.subAdminArea
                    ?: address.adminArea
                    ?: "Current Location"
                Triple(city, address.adminArea, address.countryName)
            } else {
                Triple("Current Location", null, fallbackName)
            }
        }.getOrElse {
            Triple("Current Location", null, fallbackName)
        }
    }

    private suspend fun <T> Task<T>.awaitOrNull(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener {
            if (cont.isActive) cont.resume(null)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.resume(null)
        }
    }
}
