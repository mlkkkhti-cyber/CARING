package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DevicePosition(
    val city: String = "",
    val country: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null

    val formattedLabel: String
        get() = listOf(city.trim(), country.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
}

object DeviceLocationHelper {

    val STARTUP_PERMISSIONS: Array<String> = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun hasLocationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun missingStartupPermissions(context: Context): Array<String> {
        val missing = mutableListOf<String>()
        if (!hasCameraPermission(context)) {
            missing += Manifest.permission.CAMERA
        }
        if (!hasLocationPermission(context)) {
            missing += Manifest.permission.ACCESS_COARSE_LOCATION
        }
        return missing.toTypedArray()
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveDevicePosition(context: Context): DevicePosition? {
        if (!hasLocationPermission(context)) return null
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context.applicationContext)
            var location: Location? = runCatching { client.lastLocation.await() }.getOrNull()
            if (location == null) {
                val cts = CancellationTokenSource()
                location = try {
                    client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                } catch (e: CancellationException) {
                    cts.cancel()
                    throw e
                } catch (_: Exception) {
                    cts.cancel()
                    null
                }
            }
            if (location == null) {
                location = readFallbackSystemLocation(context.applicationContext)
            }
            val loc = location ?: return null

            val (city, country) = reverseGeocodeCityCountry(context.applicationContext, loc.latitude, loc.longitude)
            DevicePosition(
                city = city.trim().take(60),
                country = country.trim().take(60),
                latitude = loc.latitude,
                longitude = loc.longitude
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun readFallbackSystemLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    private suspend fun reverseGeocodeCityCountry(
        context: Context,
        latitude: Double,
        longitude: Double
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext "" to ""
        return@withContext try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        val first = list.firstOrNull()
                        if (cont.isActive) {
                            val city = (first?.locality ?: first?.subAdminArea ?: first?.adminArea).orEmpty()
                            val country = first?.countryName.orEmpty()
                            cont.resume(city to country)
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                val first = geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                val city = (first?.locality ?: first?.subAdminArea ?: first?.adminArea).orEmpty()
                val country = first?.countryName.orEmpty()
                city to country
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            "" to ""
        }
    }
}
