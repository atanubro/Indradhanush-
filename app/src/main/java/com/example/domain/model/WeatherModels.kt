package com.example.domain.model

import com.example.data.remote.OpenWeatherResponse
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherConditionCategory {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    DRIZZLE,
    RAIN,
    THUNDERSTORM,
    SNOW,
    ATMOSPHERE
}

data class WeatherSnapshot(
    val cityName: String,
    val countryCode: String,
    val temperature: Double,
    val feelsLike: Double,
    val tempMin: Double,
    val tempMax: Double,
    val humidity: Int,
    val windSpeed: Double,
    val conditionTitle: String,
    val conditionDescription: String,
    val conditionCategory: WeatherConditionCategory,
    val isNight: Boolean,
    val useFahrenheit: Boolean,
    val updatedAtMillis: Long
) {
    val unitSymbol: String get() = if (useFahrenheit) "°F" else "°C"
    val windUnitLabel: String get() = if (useFahrenheit) "mph" else "m/s"
    val formattedTemperature: String get() = "${temperature.roundToInt()}°"
    val formattedHighLow: String get() = "H:${tempMax.roundToInt()}°  L:${tempMin.roundToInt()}°"
    val formattedFeelsLike: String get() = "Feels ${feelsLike.roundToInt()}°"
    val locationLabel: String
        get() = when {
            cityName.isNotBlank() && countryCode.isNotBlank() -> "$cityName, $countryCode"
            cityName.isNotBlank() -> cityName
            else -> "Local Weather"
        }
}

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data object MissingApiKey : WeatherUiState
    data object NeedsLocationPermission : WeatherUiState
    data class Ready(
        val snapshot: WeatherSnapshot,
        val isRefreshing: Boolean = false
    ) : WeatherUiState

    data class Error(
        val message: String,
        val lastSnapshot: WeatherSnapshot? = null
    ) : WeatherUiState
}

/**
 * Pure Kotlin mapper and validation helper for OpenWeatherMap responses.
 */
object WeatherMapper {

    fun isValidApiKey(rawKey: String?): Boolean {
        val trimmed = rawKey?.trim().orEmpty()
        if (trimmed.isBlank()) return false
        if (trimmed.equals("null", ignoreCase = true)) return false
        if (trimmed.equals("MY_OPENWEATHER_API_KEY", ignoreCase = true)) return false
        if (trimmed.startsWith("YOUR_", ignoreCase = true)) return false
        if (trimmed.startsWith("REPLACE_", ignoreCase = true)) return false
        return trimmed.length >= 8
    }

    fun classifyCondition(conditionId: Int, iconCode: String?): WeatherConditionCategory {
        val isNight = iconCode?.endsWith("n", ignoreCase = true) == true
        return when (conditionId) {
            in 200..299 -> WeatherConditionCategory.THUNDERSTORM
            in 300..399 -> WeatherConditionCategory.DRIZZLE
            in 500..599 -> WeatherConditionCategory.RAIN
            in 600..699 -> WeatherConditionCategory.SNOW
            in 700..799 -> WeatherConditionCategory.ATMOSPHERE
            800 -> if (isNight) WeatherConditionCategory.CLEAR_NIGHT else WeatherConditionCategory.CLEAR_DAY
            801, 802 -> WeatherConditionCategory.PARTLY_CLOUDY
            in 803..899 -> WeatherConditionCategory.CLOUDY
            else -> if (isNight) WeatherConditionCategory.CLEAR_NIGHT else WeatherConditionCategory.CLEAR_DAY
        }
    }

    fun toSnapshot(
        response: OpenWeatherResponse,
        useFahrenheit: Boolean,
        fetchedAtMillis: Long = System.currentTimeMillis()
    ): WeatherSnapshot {
        val primaryCondition = response.weather.firstOrNull()
        val main = response.main
        val iconCode = primaryCondition?.icon
        val isNight = iconCode?.endsWith("n", ignoreCase = true) == true
        val rawDescription = primaryCondition?.description
            ?.takeIf { it.isNotBlank() }
            ?: primaryCondition?.main
            ?: "Current conditions"
        val formattedDescription = rawDescription.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }

        return WeatherSnapshot(
            cityName = response.name.trim(),
            countryCode = response.sys?.country?.trim().orEmpty(),
            temperature = main?.temp ?: 0.0,
            feelsLike = main?.feelsLike ?: main?.temp ?: 0.0,
            tempMin = main?.tempMin ?: main?.temp ?: 0.0,
            tempMax = main?.tempMax ?: main?.temp ?: 0.0,
            humidity = main?.humidity ?: 0,
            windSpeed = response.wind?.speed ?: 0.0,
            conditionTitle = primaryCondition?.main?.ifBlank { formattedDescription } ?: formattedDescription,
            conditionDescription = formattedDescription,
            conditionCategory = classifyCondition(primaryCondition?.id ?: 800, iconCode),
            isNight = isNight,
            useFahrenheit = useFahrenheit,
            updatedAtMillis = fetchedAtMillis
        )
    }
}
