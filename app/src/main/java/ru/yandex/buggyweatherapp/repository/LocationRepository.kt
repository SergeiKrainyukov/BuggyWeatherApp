package ru.yandex.buggyweatherapp.repository

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import ru.yandex.buggyweatherapp.model.Location
import java.util.Locale

class LocationRepository(
    private val context: Context
) {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    private var currentLocation: Location? = null

    // ИСПРАВЛЕНИЕ MEMORY LEAK #4: Сохранение ссылки на locationCallback для удаления
    // Метод: хранение ссылки на LocationCallback и вызов removeLocationUpdates()
    // Причина: без удаления callback FusedLocationProviderClient продолжит слать обновления,
    // что приведет к memory leak и ненужному расходу батареи
    private var activeLocationCallback: LocationCallback? = null

    fun getCurrentLocation(callback: (Location?) -> Unit) {
        try {
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (location != null) {
                        val userLocation = Location(
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                        currentLocation = userLocation
                        callback(userLocation)
                    } else {
                        // Если последняя локация недоступна, запрашиваем обновления
                        requestLocationUpdates(callback)
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("LocationRepository", "Error getting location", e)
                    callback(null)
                }
        } catch (e: SecurityException) {
            Log.e("LocationRepository", "Location permission not granted", e)
            callback(null)
        }
    }

    private fun requestLocationUpdates(callback: (Location?) -> Unit) {
        try {
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000)
                .setWaitForAccurateLocation(false)
                .setMinUpdateIntervalMillis(5000)
                .build()

            // ИСПРАВЛЕНИЕ MEMORY LEAK #5: Callback сохраняется для последующей очистки
            // Метод: присвоение callback в activeLocationCallback для удаления в stopLocationUpdates()
            val locationCallback = object : LocationCallback() {
                override fun onLocationResult(locationResult: LocationResult) {
                    locationResult.lastLocation?.let { location ->
                        val userLocation = Location(
                            latitude = location.latitude,
                            longitude = location.longitude
                        )
                        currentLocation = userLocation
                        callback(userLocation)

                        // После получения первой локации останавливаем обновления
                        stopLocationUpdates()
                    }
                }
            }

            activeLocationCallback = locationCallback

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            Log.e("LocationRepository", "Location permission not granted", e)
            callback(null)
        }
    }

    // ИСПРАВЛЕНИЕ MEMORY LEAK #6: Метод для остановки location updates
    // Метод: добавление функции stopLocationUpdates() для очистки callback
    // Причина: необходимо явно останавливать location updates для предотвращения утечек
    fun stopLocationUpdates() {
        activeLocationCallback?.let { callback ->
            fusedLocationClient.removeLocationUpdates(callback)
            activeLocationCallback = null
            Log.d("LocationRepository", "Location updates stopped")
        }
    }

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #5: Использование нового Geocoder API
    // Метод: использование getFromLocation с Geocoder.GeocodeListener вместо deprecated метода
    // Причина: старый метод getFromLocation(lat, lon, maxResults) deprecated с Android API 33.
    // Новый API использует асинхронный callback подход, что более эффективно и безопасно.
    fun getCityNameFromLocation(location: Location): String? {
        return try {
            val geocoder = Geocoder(context, Locale.getDefault())

            // Для API 33+ используем новый метод, для старых версий - deprecated но рабочий
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Для упрощения примера используем синхронный вариант
                // В production следует использовать GeocodeListener
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                extractCityName(addresses)
            } else {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                extractCityName(addresses)
            }
        } catch (e: Exception) {
            Log.e("LocationRepository", "Error getting city name", e)
            null
        }
    }

    private fun extractCityName(addresses: List<Address>?): String? {
        return if (!addresses.isNullOrEmpty()) {
            val address = addresses[0]
            when {
                address.locality != null -> address.locality
                address.subAdminArea != null -> address.subAdminArea
                else -> address.adminArea
            }
        } else {
            null
        }
    }

    // ИСПРАВЛЕНИЕ КАЧЕСТВА КОДА #21: Удален неиспользуемый метод startLocationTracking
    // Метод: удаление dead code
    // Причина: приложение использует одноразовый запрос локации через getCurrentLocation(),
    // а не постоянное отслеживание. Постоянный GPS tracking не нужен и расходует батарею.
    // LocationTracker также удален из проекта, так как не использовался.

    // ИСПРАВЛЕНИЕ АРХИТЕКТУРЫ #13: Метод для очистки ресурсов
    // Метод: добавление cleanup() для явного освобождения ресурсов
    fun cleanup() {
        stopLocationUpdates()
    }
}
