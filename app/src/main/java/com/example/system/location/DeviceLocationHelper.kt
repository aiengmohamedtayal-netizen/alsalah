package com.example.system.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.data.datasets.OfflineCityDataset
import com.example.domain.model.CityLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume

sealed class LocationFetchResult {
    data class Success(val city: CityLocation) : LocationFetchResult()
    data object PermissionDenied : LocationFetchResult()
    data object LocationServicesOff : LocationFetchResult()
    data object Unavailable : LocationFetchResult()
}

object DeviceLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        return coarse == PackageManager.PERMISSION_GRANTED || fine == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentCityLocation(context: Context): LocationFetchResult {
        if (!hasLocationPermission(context)) return LocationFetchResult.PermissionDenied
        if (!isLocationEnabled(context)) return LocationFetchResult.LocationServicesOff

        // Stage 1: Fused Location Provider (High Accuracy with timeout)
        val fusedLive = withTimeoutOrNull(4500L) {
            getFusedCurrentLocation(context, Priority.PRIORITY_HIGH_ACCURACY)
        }

        // Stage 2: Native Android LocationManager live fix (GPS / Fused / Network)
        val nativeLive = fusedLive ?: withTimeoutOrNull(4000L) {
            getNativeCurrentLocation(context)
        }

        // Stage 3: Fused last known location
        val fusedLast = nativeLive ?: withTimeoutOrNull(1800L) {
            getFusedLastLocation(context)
        }

        // Stage 4: Native LocationManager last known across all providers (GPS, Network, Passive)
        val resolved = fusedLast ?: getBestLastKnownLocation(context)
            ?: return LocationFetchResult.Unavailable

        val city = resolveCityName(context, resolved.latitude, resolved.longitude)
        return LocationFetchResult.Success(city)
    }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedCurrentLocation(context: Context, priority: Int): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }

                client.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun getFusedLastLocation(context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun getNativeCurrentLocation(context: Context): Location? =
        suspendCancellableCoroutine { cont ->
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            val candidateProviders = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                add(LocationManager.GPS_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
            }.filter { provider ->
                try {
                    lm.isProviderEnabled(provider)
                } catch (_: Exception) {
                    false
                }
            }

            val chosenProvider = candidateProviders.firstOrNull()
            if (chosenProvider == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    lm.getCurrentLocation(
                        chosenProvider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }
                    }
                    cont.invokeOnCancellation {
                        try {
                            lm.removeUpdates(listener)
                        } catch (_: Exception) {
                        }
                    }
                    lm.requestLocationUpdates(
                        chosenProvider,
                        0L,
                        0f,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(context: Context): Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(LocationManager.FUSED_PROVIDER)
                }
                add(LocationManager.GPS_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.PASSIVE_PROVIDER)
            }
            providers.mapNotNull { provider ->
                try {
                    lm.getLastKnownLocation(provider)
                } catch (_: Exception) {
                    null
                }
            }.maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun resolveCityName(
        context: Context,
        latitude: Double,
        longitude: Double
    ): CityLocation = withContext(Dispatchers.IO) {
        val deviceTz = TimeZone.getDefault().id
        val geocoded = try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale("ar"))
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                val addr = addresses?.firstOrNull()
                val locality = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
                val country = addr?.countryName
                if (!locality.isNullOrBlank()) {
                    CityLocation(
                        id = "gps_${latitude.toInt()}_${longitude.toInt()}",
                        nameAr = locality,
                        countryAr = country ?: "موقعي الحالي",
                        latitude = latitude,
                        longitude = longitude,
                        timeZoneId = deviceTz
                    )
                } else {
                    null
                }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }

        geocoded ?: OfflineCityDataset.nearestCityOrCustom(latitude, longitude).copy(
            latitude = latitude,
            longitude = longitude,
            timeZoneId = deviceTz
        )
    }
}
