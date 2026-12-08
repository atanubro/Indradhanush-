package com.example.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.remote.OpenWeatherApiService
import com.example.domain.model.WeatherMapper
import com.example.domain.model.WeatherSnapshot
import com.example.domain.model.WeatherUiState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class WeatherRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiServiceProvider: dagger.Lazy<OpenWeatherApiService>
) {
    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    @Volatile
    private var cachedSnapshot: WeatherSnapshot? = null

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    suspend fun refreshWeather(
        useFahrenheit: Boolean,
        forceRefresh: Boolean = false
    ) {
        val apiKey = BuildConfig.OPENWEATHER_API_KEY.trim()
        if (!WeatherMapper.isValidApiKey(apiKey)) {
            _weatherState.value = WeatherUiState.MissingApiKey
            return
        }

        if (!hasLocationPermission()) {
            _weatherState.value = WeatherUiState.NeedsLocationPermission
            return
        }

        val now = System.currentTimeMillis()
        val cached = cachedSnapshot
        if (!forceRefresh &&
            cached != null &&
            cached.useFahrenheit == useFahrenheit &&
            (now - cached.updatedAtMillis) < CACHE_TTL_MS
        ) {
            _weatherState.value = WeatherUiState.Ready(snapshot = cached, isRefreshing = false)
            return
        }

        _weatherState.value = if (cached != null) {
            WeatherUiState.Ready(snapshot = cached, isRefreshing = true)
        } else {
            WeatherUiState.Loading
        }

        val location = withContext(Dispatchers.IO) { resolveBestDeviceLocation() }
        if (location == null) {
            _weatherState.value = WeatherUiState.Error(
                message = "Location unavailable — turn on device location and tap refresh",
                lastSnapshot = cached
            )
            return
        }

        try {
            val units = if (useFahrenheit) "imperial" else "metric"
            val response = withContext(Dispatchers.IO) {
                apiServiceProvider.get().getCurrentWeather(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    units = units,
                    apiKey = apiKey
                )
            }
            val snapshot = WeatherMapper.toSnapshot(
                response = response,
                useFahrenheit = useFahrenheit,
                fetchedAtMillis = System.currentTimeMillis()
            )
            cachedSnapshot = snapshot
            _weatherState.value = WeatherUiState.Ready(snapshot = snapshot, isRefreshing = false)
        } catch (e: HttpException) {
            val msg = when (e.code()) {
                401 -> "Invalid OpenWeatherMap API key — verify OPENWEATHER_API_KEY in Secrets"
                429 -> "OpenWeatherMap rate limit reached — try again shortly"
                else -> "Weather service error (${e.code()}) — tap to retry"
            }
            _weatherState.value = WeatherUiState.Error(message = msg, lastSnapshot = cached)
        } catch (_: IOException) {
            _weatherState.value = WeatherUiState.Error(
                message = "No internet connection — tap refresh to retry",
                lastSnapshot = cached
            )
        } catch (_: Exception) {
            _weatherState.value = WeatherUiState.Error(
                message = "Unable to load local weather right now",
                lastSnapshot = cached
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveBestDeviceLocation(): Location? {
        if (!hasLocationPermission()) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        var bestLastKnown: Location? = null
        for (provider in candidateProviders) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (bestLastKnown == null || loc.time > bestLastKnown.time) {
                bestLastKnown = loc
            }
        }

        val now = System.currentTimeMillis()
        if (bestLastKnown != null && (now - bestLastKnown.time) < LOCATION_FRESHNESS_MS) {
            return bestLastKnown
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val liveProvider = candidateProviders.firstOrNull { provider ->
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
            }
            if (liveProvider != null) {
                val liveFix = withTimeoutOrNull(4_500L) {
                    requestSingleCurrentLocationApi30(manager, liveProvider)
                }
                if (liveFix != null) return liveFix
            }
        }

        return bestLastKnown
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleCurrentLocationApi30(
        manager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            if (cont.isActive) cont.resume(null)
            return@suspendCancellableCoroutine
        }
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        runCatching {
            manager.getCurrentLocation(
                provider,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (cont.isActive) cont.resume(location)
            }
        }.onFailure {
            if (cont.isActive) cont.resume(null)
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 15 * 60 * 1000L
        private const val LOCATION_FRESHNESS_MS = 30 * 60 * 1000L
    }
}
